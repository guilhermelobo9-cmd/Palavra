import AVFoundation
import Foundation

final class SpeechPlayer: NSObject, AVSpeechSynthesizerDelegate {
    private let synthesizer = AVSpeechSynthesizer()
    var onMessage: ((String?) -> Void)?

    override init() {
        super.init()
        synthesizer.delegate = self
    }

    func speak(_ text: String, language: String) {
        stop()
        let voices = AVSpeechSynthesisVoice.speechVoices()
        let exact = voices.first { $0.language.caseInsensitiveCompare(language) == .orderedSame }
        let languageCode = String(language.prefix(2))
        let fallback = voices.first { $0.language.lowercased().hasPrefix(languageCode.lowercased()) }
        guard let voice = exact ?? fallback ?? AVSpeechSynthesisVoice(language: language) else {
            onMessage?("Não há voz offline instalada para este idioma.")
            return
        }
        let utterance = AVSpeechUtterance(string: text)
        utterance.voice = voice
        utterance.rate = AVSpeechUtteranceDefaultSpeechRate
        onMessage?(nil)
        synthesizer.speak(utterance)
    }

    func stop() {
        if synthesizer.isSpeaking { synthesizer.stopSpeaking(at: .immediate) }
    }
}
