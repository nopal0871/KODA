#include "oboe_sink.h"

#include <android/log.h>

#define LOG_TAG "KodaAudio"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

namespace koda {

bool OboeSink::start() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (stream_ && !broken_.load()) return true;

    // A previous stream died: drop it before opening a new one.
    stream_.reset();
    broken_.store(false);

    oboe::AudioStreamBuilder builder;
    builder.setDirection(oboe::Direction::Output)
        ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
        ->setSharingMode(oboe::SharingMode::Exclusive)
        ->setFormat(oboe::AudioFormat::Float)
        ->setFormatConversionAllowed(true)
        ->setChannelCount(oboe::ChannelCount::Stereo)
        ->setUsage(oboe::Usage::Media)
        ->setDataCallback(this)
        ->setErrorCallback(this);

    oboe::Result result = builder.openStream(stream_);
    if (result != oboe::Result::OK) {
        LOGE("openStream failed: %s", oboe::convertToText(result));
        stream_.reset();
        return false;
    }

    // Only safe here: the stream is open but not started, so nothing is rendering.
    engine_.setSampleRate(static_cast<double>(stream_->getSampleRate()));
    channelCount_.store(stream_->getChannelCount());
    stream_->setBufferSizeInFrames(stream_->getFramesPerBurst() * 2);

    result = stream_->requestStart();
    if (result != oboe::Result::OK) {
        LOGE("requestStart failed: %s", oboe::convertToText(result));
        stream_->close();
        stream_.reset();
        return false;
    }

    LOGI("stream started: %d Hz, %d ch, burst %d frames", stream_->getSampleRate(),
         stream_->getChannelCount(), stream_->getFramesPerBurst());
    return true;
}

void OboeSink::stop() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (stream_) {
        stream_->requestStop();
        stream_->close();
        stream_.reset();
    }
    broken_.store(false);
}

oboe::DataCallbackResult OboeSink::onAudioReady(oboe::AudioStream* /*stream*/, void* audioData,
                                                int32_t numFrames) {
    engine_.render(static_cast<float*>(audioData), numFrames, channelCount_.load());
    return oboe::DataCallbackResult::Continue;
}

void OboeSink::onErrorAfterClose(oboe::AudioStream* /*stream*/, oboe::Result error) {
    LOGE("stream closed by error: %s", oboe::convertToText(error));
    broken_.store(true);  // the next start() reopens the stream
}

}  // namespace koda
