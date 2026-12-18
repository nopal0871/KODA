#include <cmath>
#include <cstdio>
#include <vector>

#include "synth_engine.h"

static int g_failures = 0;

#define CHECK(cond)                                                          \
    do {                                                                     \
        if (!(cond)) {                                                       \
            std::printf("FAIL %s:%d: %s\n", __FILE__, __LINE__, #cond);      \
            g_failures++;                                                    \
        }                                                                    \
    } while (0)

static constexpr double kRate = 48000.0;

static std::vector<float> renderMono(koda::SynthEngine& engine, int frames) {
    std::vector<float> buf(static_cast<size_t>(frames));
    engine.render(buf.data(), frames, 1);
    return buf;
}

static float peak(const std::vector<float>& v) {
    float p = 0.0f;
    for (float s : v) p = std::fmax(p, std::fabs(s));
    return p;
}

static int positiveCrossings(const std::vector<float>& v) {
    int count = 0;
    for (size_t i = 1; i < v.size(); i++) {
        if (v[i - 1] < 0.0f && v[i] >= 0.0f) count++;
    }
    return count;
}

static void testSilenceWithoutEvents() {
    koda::SynthEngine engine(kRate);
    CHECK(peak(renderMono(engine, 1024)) == 0.0f);
    CHECK(engine.activeVoices() == 0);
}

static void testPitchIsA440() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(69, 100);
    renderMono(engine, 4800);  // skip the attack
    auto v = renderMono(engine, 24000);  // 0.5 s -> 220 cycles
    int crossings = positiveCrossings(v);
    CHECK(crossings >= 219 && crossings <= 221);
    CHECK(peak(v) > 0.05f);
}

static void testAttackHasNoClick() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 127);
    auto v = renderMono(engine, 64);
    CHECK(std::fabs(v[0]) < 0.01f);
}

static void testReleaseFadesToSilence() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 100);
    renderMono(engine, 4800);
    CHECK(engine.activeVoices() == 1);
    engine.noteOff(60);
    renderMono(engine, 9600);  // 200 ms, longer than the 80 ms release
    CHECK(engine.activeVoices() == 0);
    CHECK(peak(renderMono(engine, 512)) == 0.0f);
}

static void testVelocityScalesLevel() {
    koda::SynthEngine loud(kRate);
    koda::SynthEngine quiet(kRate);
    loud.noteOn(69, 127);
    quiet.noteOn(69, 32);
    renderMono(loud, 4800);
    renderMono(quiet, 4800);
    CHECK(peak(renderMono(loud, 4800)) > 2.0f * peak(renderMono(quiet, 4800)));
}

static void testPolyphonyStealsAndStaysBounded() {
    koda::SynthEngine engine(kRate);
    for (int n = 0; n < 24; n++) engine.noteOn(40 + n, 127);
    auto v = renderMono(engine, 9600);
    CHECK(engine.activeVoices() == koda::SynthEngine::kMaxVoices);
    for (float s : v) {
        CHECK(!std::isnan(s));
        CHECK(s >= -1.0f && s <= 1.0f);
    }
}

static void testRetriggerReusesVoice() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 100);
    engine.noteOn(60, 100);
    engine.noteOn(60, 100);
    renderMono(engine, 256);
    CHECK(engine.activeVoices() == 1);
}

static void testAllNotesOff() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(60, 100);
    engine.noteOn(64, 100);
    renderMono(engine, 4800);
    engine.allNotesOff();
    renderMono(engine, 9600);
    CHECK(engine.activeVoices() == 0);
}

static void testStereoInterleaving() {
    koda::SynthEngine engine(kRate);
    engine.noteOn(69, 100);
    std::vector<float> buf(2 * 512);
    engine.render(buf.data(), 512, 2);
    bool identical = true;
    for (int i = 0; i < 512; i++) identical = identical && buf[2 * i] == buf[2 * i + 1];
    CHECK(identical);
    CHECK(peak(buf) > 0.0f);
}

static void testQueueOverflowDropsInsteadOfBlocking() {
    koda::SynthEngine engine(kRate);
    int accepted = 0;
    for (int i = 0; i < 1000; i++) {
        if (engine.noteOn(60, 100)) accepted++;
    }
    CHECK(accepted == 255);  // capacity 256 holds 255 events
    renderMono(engine, 64);  // draining must not crash
    CHECK(engine.noteOn(60, 100));
}

static void testSampleRateChangeScalesPitch() {
    koda::SynthEngine engine(48000.0);
    engine.setSampleRate(44100.0);
    engine.noteOn(69, 100);
    std::vector<float> warmup(4410);
    engine.render(warmup.data(), 4410, 1);
    std::vector<float> v(22050);  // 0.5 s at 44.1 kHz
    engine.render(v.data(), 22050, 1);
    int crossings = positiveCrossings(v);
    CHECK(crossings >= 219 && crossings <= 221);
}

static int firstNonZero(const std::vector<float>& v) {
    for (size_t i = 0; i < v.size(); i++) {
        if (v[i] != 0.0f) return static_cast<int>(i);
    }
    return -1;
}

static void loadOneNote(koda::SynthEngine& engine, int32_t start, int32_t duration, int32_t length) {
    const int32_t notes[4] = {start, duration, 69, 100};
    CHECK(engine.setPattern(notes, 1, length) == 1);
}

static void testSequencerStartsNoteSampleAccurately() {
    koda::SynthEngine engine(kRate);
    engine.setTempo(120.0);               // 480 ticks = 0.5 s = 24000 frames
    loadOneNote(engine, 480, 240, 1920);
    engine.transportPlay();
    auto v = renderMono(engine, 48000);
    int first = firstNonZero(v);
    CHECK(first >= 23999 && first <= 24002);
}

static void testSequencerFollowsTempo() {
    koda::SynthEngine engine(kRate);
    engine.setTempo(240.0);               // twice as fast: 480 ticks = 12000 frames
    loadOneNote(engine, 480, 240, 1920);
    engine.transportPlay();
    auto v = renderMono(engine, 48000);
    int first = firstNonZero(v);
    CHECK(first >= 11999 && first <= 12002);
}

static void testSequencerReleasesAndLoops() {
    koda::SynthEngine engine(kRate);
    engine.setTempo(120.0);
    loadOneNote(engine, 0, 240, 480);     // 0.25 s note in a 0.5 s loop
    engine.transportPlay();
    auto v = renderMono(engine, 48000);   // 1 s = two loops
    auto windowPeak = [&](double fromSec, double toSec) {
        float p = 0.0f;
        for (int i = static_cast<int>(fromSec * kRate); i < static_cast<int>(toSec * kRate); i++) {
            p = std::fmax(p, std::fabs(v[static_cast<size_t>(i)]));
        }
        return p;
    };
    CHECK(windowPeak(0.05, 0.2) > 0.05f);   // first note sounding
    CHECK(windowPeak(0.40, 0.48) == 0.0f);  // released (0.25 s + 80 ms)
    CHECK(windowPeak(0.55, 0.70) > 0.05f);  // loop restarted
    CHECK(windowPeak(0.90, 0.98) == 0.0f);
}

static void testSequencerStopSilencesAndResets() {
    koda::SynthEngine engine(kRate);
    engine.setTempo(120.0);
    loadOneNote(engine, 0, 1920, 1920);
    engine.transportPlay();
    renderMono(engine, 4800);
    CHECK(engine.activeVoices() == 1);
    engine.transportStop();
    renderMono(engine, 9600);
    CHECK(engine.activeVoices() == 0);
    CHECK(peak(renderMono(engine, 2048)) == 0.0f);
    engine.transportPlay();               // restarts from the top
    renderMono(engine, 4800);
    CHECK(engine.activeVoices() == 1);
}

static void testSetPatternWhilePlayingIsSafe() {
    koda::SynthEngine engine(kRate);
    engine.setTempo(300.0);
    loadOneNote(engine, 0, 120, 480);
    engine.transportPlay();
    for (int round = 0; round < 50; round++) {
        loadOneNote(engine, (round * 37) % 400, 60, 480);
        auto v = renderMono(engine, 480);
        for (float s : v) CHECK(s >= -1.0f && s <= 1.0f && !std::isnan(s));
    }
}

static void testSetPatternValidatesAndCapsNotes() {
    koda::SynthEngine engine(kRate);
    const int32_t notes[] = {
        0, 100, 60, 100,     // ok
        -5, 100, 60, 100,    // negative start
        2000, 100, 60, 100,  // starts after the pattern end
        10, 0, 60, 100,      // zero length
        10, 100, 200, 100,   // pitch out of range
        10, 100, 62, 900     // velocity clamps, still accepted
    };
    CHECK(engine.setPattern(notes, 6, 1920) == 2);

    std::vector<int32_t> many;
    for (int i = 0; i < 1500; i++) {
        many.push_back(i);
        many.push_back(10);
        many.push_back(60);
        many.push_back(100);
    }
    CHECK(engine.setPattern(many.data(), 1500, 4000) == 1024);
    CHECK(engine.setPattern(nullptr, 5, 1920) == 0);
}

int main() {
    testSilenceWithoutEvents();
    testPitchIsA440();
    testAttackHasNoClick();
    testReleaseFadesToSilence();
    testVelocityScalesLevel();
    testPolyphonyStealsAndStaysBounded();
    testRetriggerReusesVoice();
    testAllNotesOff();
    testStereoInterleaving();
    testQueueOverflowDropsInsteadOfBlocking();
    testSampleRateChangeScalesPitch();
    testSequencerStartsNoteSampleAccurately();
    testSequencerFollowsTempo();
    testSequencerReleasesAndLoops();
    testSequencerStopSilencesAndResets();
    testSetPatternWhilePlayingIsSafe();
    testSetPatternValidatesAndCapsNotes();
    if (g_failures == 0) std::printf("All native engine tests passed.\n");
    return g_failures == 0 ? 0 : 1;
}
