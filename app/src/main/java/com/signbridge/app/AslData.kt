package com.signbridge.app

/** The 26 letters plus the two extra classes the model was trained on. */
object AslData {

    val letters: List<String> = ('A'..'Z').map { it.toString() }

    /** Short, practical description of each fingerspelled letter. */
    val howTo: Map<String, String> = mapOf(
        "A" to "Close your hand into a fist, fingers together, thumb resting against the side of your index finger.",
        "B" to "Hold your hand flat with the four fingers together pointing up, and fold your thumb across your palm.",
        "C" to "Curve your whole hand into a C shape, as if holding a small ball.",
        "D" to "Point your index finger up, and touch your thumb to the tips of the other three fingers.",
        "E" to "Bend all four fingers down at the knuckles and tuck your thumb in front of them.",
        "F" to "Touch your index finger and thumb together in a circle, with the other three fingers straight up.",
        "G" to "Point your index finger and thumb sideways, parallel to each other.",
        "H" to "Hold your index and middle fingers together and point them sideways.",
        "I" to "Make a fist and raise only your little finger.",
        "J" to "Start from I and draw a J in the air with your little finger.",
        "K" to "Raise your index and middle fingers in a V and put your thumb between them.",
        "L" to "Point your index finger up and your thumb out, making an L.",
        "M" to "Fold three fingers down over your thumb, which is tucked under them.",
        "N" to "Fold two fingers down over your thumb.",
        "O" to "Curve all your fingers so their tips touch your thumb, making an O.",
        "P" to "Make a K shape but point the middle finger down toward the floor.",
        "Q" to "Point your index finger and thumb downward, parallel to each other.",
        "R" to "Cross your index and middle fingers.",
        "S" to "Make a fist and lay your thumb across the front of your fingers.",
        "T" to "Make a fist and tuck your thumb between your index and middle fingers.",
        "U" to "Hold your index and middle fingers together and point them up.",
        "V" to "Point your index and middle fingers up and spread them apart.",
        "W" to "Point your index, middle and ring fingers up, spread apart.",
        "X" to "Make a fist and bend your index finger into a hook.",
        "Y" to "Stretch your thumb and little finger out and keep the rest of the fingers closed.",
        "Z" to "Point your index finger and draw a Z in the air."
    )

    fun howToFor(letter: String): String = howTo[letter] ?: "This is not a letter: it is a helper sign used while spelling."
}
