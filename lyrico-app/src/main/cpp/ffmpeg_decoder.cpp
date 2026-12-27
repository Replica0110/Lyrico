#include <jni.h>
#include <unistd.h>
#include <cerrno>
#include <algorithm>
#include <cstring>
#include <memory>
#include <string>
extern "C" {
#include "libavformat/avformat.h"
#include "libavcodec/avcodec.h"
#include "libswresample/swresample.h"
}

namespace {
struct Decoder {
    int fd = -1;
    int64_t offset = 0, length = -1, position = 0;
    AVIOContext* io = nullptr;
    AVFormatContext* format = nullptr;
    AVCodecContext* codec = nullptr;
    SwrContext* resampler = nullptr;
    AVPacket* packet = nullptr;
    AVFrame* frame = nullptr;
    int stream = -1;
    bool draining = false;
    int rate = 0, channels = 0, frameBytes = 0;
    AVSampleFormat inputFormat = AV_SAMPLE_FMT_NONE;
    int64_t frameCount = 0, startPts = 0, framesLeft = -1;
    int64_t seekTarget = -1, discardFrames = 0;
    uint8_t* pcm = nullptr;
    unsigned pcmCapacity = 0;
    ~Decoder() {
        av_free(pcm);
        av_frame_free(&frame);
        av_packet_free(&packet);
        swr_free(&resampler);
        avcodec_free_context(&codec);
        avformat_close_input(&format);
        if (io) av_freep(&io->buffer);
        avio_context_free(&io);
        if (fd >= 0) close(fd);
    }
};
int readInput(void* opaque, uint8_t* data, int size) {
    auto* d = static_cast<Decoder*>(opaque);
    if (d->length >= 0) size = static_cast<int>(std::min<int64_t>(size, d->length - d->position));
    if (size <= 0) return AVERROR_EOF;
    ssize_t count;
    do { count = pread(d->fd, data, size, d->offset + d->position); } while (count < 0 && errno == EINTR);
    if (count < 0) return AVERROR(errno);
    if (count == 0) return AVERROR_EOF;
    d->position += count;
    return static_cast<int>(count);
}
int64_t seekInput(void* opaque, int64_t offset, int whence) {
    auto* d = static_cast<Decoder*>(opaque);
    if (whence == AVSEEK_SIZE) return d->length >= 0 ? d->length : AVERROR(ENOSYS);
    whence &= ~AVSEEK_FORCE;
    int64_t next;
    if (whence == SEEK_SET) next = offset;
    else if (whence == SEEK_CUR) next = d->position + offset;
    else if (whence == SEEK_END && d->length >= 0) next = d->length + offset;
    else return AVERROR(ENOSYS);
    if (next < 0 || (d->length >= 0 && next > d->length)) return AVERROR(EINVAL);
    d->position = next;
    return next;
}
void fail(JNIEnv* env, const char* operation, int error) {
    char detail[AV_ERROR_MAX_STRING_SIZE];
    av_strerror(error, detail, sizeof(detail));
    std::string message = std::string(operation) + ": " + detail;
    env->ThrowNew(env->FindClass("java/io/IOException"), message.c_str());
}
Decoder* get(jlong pointer) { return reinterpret_cast<Decoder*>(pointer); }
bool isAlacOrApe(AVCodecID id) { return id == AV_CODEC_ID_ALAC || id == AV_CODEC_ID_APE; }
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_openNative(
        JNIEnv* env, jobject, jint fd, jlong offset, jlong length, jboolean pcm16) {
    auto d = std::make_unique<Decoder>();
    d->fd = dup(fd);
    if (d->fd < 0) { fail(env, "dup", AVERROR(errno)); return 0; }
    d->offset = offset;
    d->length = length;
    uint8_t* buffer = static_cast<uint8_t*>(av_malloc(32768));
    if (!buffer) { fail(env, "allocate input", AVERROR(ENOMEM)); return 0; }
    d->io = avio_alloc_context(buffer, 32768, 0, d.get(), readInput, nullptr, seekInput);
    if (!d->io) { av_free(buffer); fail(env, "allocate IO", AVERROR(ENOMEM)); return 0; }
    d->format = avformat_alloc_context();
    if (!d->format) { fail(env, "allocate format", AVERROR(ENOMEM)); return 0; }
    d->format->pb = d->io;
    d->format->flags |= AVFMT_FLAG_CUSTOM_IO;
    int result = avformat_open_input(&d->format, nullptr, nullptr, nullptr);
    if (result < 0) { fail(env, "open audio", result); return 0; }
    result = avformat_find_stream_info(d->format, nullptr);
    if (result < 0) { fail(env, "read audio format", result); return 0; }
    d->stream = av_find_best_stream(d->format, AVMEDIA_TYPE_AUDIO, -1, -1, nullptr, 0);
    if (d->stream < 0) { fail(env, "find audio track", d->stream); return 0; }
    auto* stream = d->format->streams[d->stream];
    auto* parameters = stream->codecpar;
    const auto* decoder = avcodec_find_decoder(parameters->codec_id);
    if (!decoder) {
        env->ThrowNew(env->FindClass("java/lang/UnsupportedOperationException"), "No FFmpeg decoder for this audio codec");
        return 0;
    }
    d->codec = avcodec_alloc_context3(decoder);
    if (!d->codec) { fail(env, "allocate decoder", AVERROR(ENOMEM)); return 0; }
    result = avcodec_parameters_to_context(d->codec, parameters);
    d->codec->pkt_timebase = stream->time_base;
    if (result >= 0) result = avcodec_open2(d->codec, d->codec->codec, nullptr);
    if (result < 0) { fail(env, "open audio decoder", result); return 0; }
    d->rate = d->codec->sample_rate;
    d->channels = d->codec->ch_layout.nb_channels;
    if (d->rate <= 0 || d->channels <= 0) { fail(env, "invalid audio format", AVERROR_INVALIDDATA); return 0; }
    if (stream->start_time != AV_NOPTS_VALUE) d->startPts = stream->start_time;
    // A bitrate estimate (ADTS) or a coarse time base (ASF) is a duration hint, not a PCM size.
    if (stream->duration > 0 && d->format->duration_estimation_method != AVFMT_DURATION_FROM_BITRATE &&
        av_cmp_q(stream->time_base, {1, d->rate}) <= 0) {
        d->frameCount = std::max<int64_t>(0, av_rescale_q(stream->duration, stream->time_base, {1, d->rate}));
        if (parameters->codec_id == AV_CODEC_ID_OPUS && std::strcmp(d->format->iformat->name, "ogg") == 0) {
            d->frameCount = std::max<int64_t>(0, d->frameCount - parameters->initial_padding);
        }
        if (d->frameCount > 0) d->framesLeft = d->frameCount;
    }
    const auto outputFormat = pcm16 ? AV_SAMPLE_FMT_S16 : AV_SAMPLE_FMT_FLT;
    d->inputFormat = d->codec->sample_fmt;
    d->frameBytes = d->channels * av_get_bytes_per_sample(outputFormat);
    result = swr_alloc_set_opts2(&d->resampler, &d->codec->ch_layout, outputFormat, d->rate,
                               &d->codec->ch_layout, d->inputFormat, d->rate, 0, nullptr);
    if (result >= 0) result = swr_init(d->resampler);
    if (result < 0) { fail(env, "initialize PCM conversion", result); return 0; }
    d->packet = av_packet_alloc();
    d->frame = av_frame_alloc();
    if (!d->packet || !d->frame) { fail(env, "allocate decode buffers", AVERROR(ENOMEM)); return 0; }
    return reinterpret_cast<jlong>(d.release());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_mimeTypeNative(JNIEnv* env, jobject, jlong pointer) {
    const auto id = get(pointer)->codec->codec_id;
    switch (id) {
        case AV_CODEC_ID_APE: return env->NewStringUTF("audio/x-ape");
        case AV_CODEC_ID_MP3: return env->NewStringUTF("audio/mpeg");
        case AV_CODEC_ID_AAC_LATM: return env->NewStringUTF("audio/mp4a-latm");
        case AV_CODEC_ID_WMAV1: case AV_CODEC_ID_WMAV2: case AV_CODEC_ID_WMAPRO: case AV_CODEC_ID_WMALOSSLESS:
            return env->NewStringUTF("audio/x-ms-wma");
        default: return env->NewStringUTF((std::string("audio/") + avcodec_get_name(id)).c_str());
    }
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_formatNative(JNIEnv* env, jobject, jlong pointer) {
    auto* d = get(pointer);
    jint values[] = { d->rate, d->channels };
    jintArray result = env->NewIntArray(2);
    if (result) env->SetIntArrayRegion(result, 0, 2, values);
    return result;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_frameCountNative(JNIEnv*, jobject, jlong pointer) {
    return get(pointer)->frameCount;
}

extern "C" JNIEXPORT void JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_seekToFrameNative(
        JNIEnv* env, jobject, jlong pointer, jlong frame) {
    auto* d = get(pointer);
    if (d->frameCount > 0 && frame >= d->frameCount) {
        d->framesLeft = 0;
        return;
    }
    // Overlap and bit reservoirs need previous packets. Include the negative-PTS priming
    // packet when seeking near the beginning of an AAC track in an MP4 edit list.
    const auto preroll = isAlacOrApe(d->codec->codec_id) ? 0 : d->rate;
    const auto anchor = std::max<int64_t>(0, frame - preroll);
    const auto timeBase = d->codec->pkt_timebase;
    auto timestamp = av_sat_add64(d->startPts, av_rescale_q_rnd(anchor, {1, d->rate}, timeBase, AV_ROUND_DOWN));
    if (anchor == 0) {
        const auto* first = avformat_index_get_entry(d->format->streams[d->stream], 0);
        if (first) timestamp = std::min(timestamp, first->timestamp);
    }
    int result = av_seek_frame(d->format, d->stream, timestamp, AVSEEK_FLAG_BACKWARD);
    if (result < 0) { fail(env, "seek audio", result); return; }
    avcodec_flush_buffers(d->codec);
    av_frame_unref(d->frame);
    av_packet_unref(d->packet);
    result = swr_init(d->resampler);
    if (result < 0) { fail(env, "reset PCM conversion", result); return; }
    d->draining = false;
    d->framesLeft = d->frameCount > 0 ? d->frameCount - frame : -1;
    // Ogg resets its initial trimming on seek. Its first negative timestamp recovers the pre-skip.
    const bool countFromStart = anchor == 0 && d->codec->codec_id != AV_CODEC_ID_OPUS;
    d->seekTarget = countFromStart ? -1 : frame;
    d->discardFrames = countFromStart ? frame : 0;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_durationNative(JNIEnv*, jobject, jlong pointer) {
    auto* d = get(pointer);
    if (d->frameCount > 0) return av_rescale_q(d->frameCount, {1, d->rate}, AV_TIME_BASE_Q);
    auto* stream = d->format->streams[d->stream];
    if (stream->duration != AV_NOPTS_VALUE)
        return av_rescale_q(stream->duration, stream->time_base, AV_TIME_BASE_Q);
    return d->format->duration == AV_NOPTS_VALUE ? 0 : d->format->duration;
}

extern "C" JNIEXPORT jobject JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_readNative(JNIEnv* env, jobject, jlong pointer) {
    auto* d = get(pointer);
    if (d->framesLeft == 0) return nullptr;
    while (true) {
        int result = avcodec_receive_frame(d->codec, d->frame);
        if (result == AVERROR_EOF) return nullptr;
        if (result == 0) {
            if (d->frame->sample_rate != d->rate || d->frame->ch_layout.nb_channels != d->channels ||
                d->frame->format != d->inputFormat || av_channel_layout_compare(&d->frame->ch_layout, &d->codec->ch_layout)) {
                fail(env, "audio format changed", AVERROR_INVALIDDATA); return nullptr;
            }
            // Only the first decoded block of a multi-block APE packet carries its timestamp.
            // Count down in PCM frames from that anchor, including whole blocks before the target.
            if (d->seekTarget >= 0) {
                const auto pts = d->frame->best_effort_timestamp;
                if (pts == AV_NOPTS_VALUE) { fail(env, "missing seek timestamp", AVERROR_INVALIDDATA); return nullptr; }
                const auto relative = av_sat_sub64(pts, d->startPts);
                const auto id = d->codec->codec_id;
                auto first = av_rescale_q(relative, d->codec->pkt_timebase, {1, d->rate});
                if ((id == AV_CODEC_ID_WMAV1 || id == AV_CODEC_ID_WMAV2) && d->codec->delay >= 2) {
                    // ASF timestamps are milliseconds. Align to WMA blocks, then account for
                    // the two blocks the decoder drops both at startup and after a flush.
                    const int block = d->codec->delay / 2;
                    first = av_rescale_q(relative, d->codec->pkt_timebase, {block, d->rate}) * block - d->codec->delay;
                }
                if (first > d->seekTarget) { fail(env, "inexact audio seek", AVERROR_INVALIDDATA); return nullptr; }
                d->discardFrames = av_sat_sub64(d->seekTarget, first);
                d->seekTarget = -1;
            }
            if (d->discardFrames >= d->frame->nb_samples) {
                d->discardFrames -= d->frame->nb_samples;
                av_frame_unref(d->frame);
                continue;
            }
            av_fast_malloc(&d->pcm, &d->pcmCapacity, static_cast<size_t>(d->frame->nb_samples) * d->frameBytes);
            if (!d->pcm) { fail(env, "allocate PCM", AVERROR(ENOMEM)); return nullptr; }
            uint8_t* output = d->pcm;
            result = swr_convert(d->resampler, &output, d->frame->nb_samples,
                                 const_cast<const uint8_t**>(d->frame->extended_data), d->frame->nb_samples);
            av_frame_unref(d->frame);
            if (result < 0) { fail(env, "convert PCM", result); return nullptr; }
            const auto skip = std::min<int64_t>(result, d->discardFrames);
            d->discardFrames -= skip;
            if (result == skip) continue;
            auto frames = result - skip;
            if (d->framesLeft >= 0) {
                frames = std::min(frames, d->framesLeft);
                d->framesLeft -= frames;
            }
            return env->NewDirectByteBuffer(output + skip * d->frameBytes, frames * d->frameBytes);
        }
        if (result != AVERROR(EAGAIN) || d->draining) {
            fail(env, "decode audio", result); return nullptr;
        }
        do {
            av_packet_unref(d->packet);
            result = av_read_frame(d->format, d->packet);
        } while (result >= 0 && d->packet->stream_index != d->stream);
        if (result == AVERROR_EOF) {
            d->draining = true;
            result = avcodec_send_packet(d->codec, nullptr);
        } else if (result >= 0) {
            if (d->packet->flags & AV_PKT_FLAG_CORRUPT) { fail(env, "corrupt audio packet", AVERROR_INVALIDDATA); return nullptr; }
            result = avcodec_send_packet(d->codec, d->packet);
        }
        av_packet_unref(d->packet);
        if (result < 0) { fail(env, "read audio packet", result); return nullptr; }
    }
}

extern "C" JNIEXPORT void JNICALL
Java_com_lonx_lyrico_platform_audio_FfmpegAudioDecoder_closeNative(JNIEnv*, jobject, jlong pointer) { delete get(pointer); }
