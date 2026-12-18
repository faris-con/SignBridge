package com.signbridge.app

/**
 * Same idea as the laptop script: a letter is only added after it has been
 * recognised for several frames in a row, so a shaky camera does not spam letters.
 * The same letter is not added twice until the hand leaves the frame.
 */
class LetterAccumulator(private val confirmFrames: Int = 15) {

    var sentence: String = ""
        private set

    var current: String = ""
        private set

    /** 0..1 progress of the letter currently being confirmed. */
    var progress: Float = 0f
        private set

    private var count = 0
    private var lastConfirmed = ""

    fun onPrediction(label: String?) {
        if (label.isNullOrEmpty()) {
            current = ""
            count = 0
            progress = 0f
            lastConfirmed = ""
            return
        }
        if (label == current) {
            count++
        } else {
            current = label
            count = 1
        }
        progress = (count.toFloat() / confirmFrames).coerceAtMost(1f)
        if (count >= confirmFrames && current != lastConfirmed) {
            append(current)
            lastConfirmed = current
        }
    }

    fun append(label: String) {
        when (label.lowercase()) {
            "space" -> sentence += " "
            "del" -> if (sentence.isNotEmpty()) sentence = sentence.dropLast(1)
            "nothing" -> Unit
            else -> sentence += label
        }
    }

    fun space() { sentence += " " }

    fun delete() { if (sentence.isNotEmpty()) sentence = sentence.dropLast(1) }

    fun clear() {
        sentence = ""
        lastConfirmed = ""
    }
}
