package com.thandapanda.lockedin

import java.time.LocalDate

object Quotes {
    private val list = listOf(
        "Rest is earned, not demanded. Earn it first.",
        "Ten focused minutes beat an hour of 'I'll start soon'.",
        "Your future self is watching what you do in the next 30 minutes.",
        "You don't need motivation. You need to open the book.",
        "One chapter today is one fear less on exam day.",
        "Discipline is choosing what you want most over what you want now.",
        "Everyone is tired. The ones who still study are the ones who win.",
        "Don't compare your start with someone else's middle. Just begin.",
        "A small step done today beats a perfect plan done never.",
        "The phone will still be there after your goal is done.",
        "Be the student you'd be proud to be on result day.",
        "Behind every good score is a boring, consistent routine.",
        "Panic is solved by starting. Pick one chapter and begin.",
        "Late is better than never, and now is better than late.",
        "Close the app. Open the chapter. That's the whole trick.",
        "Hard now, easy later. Easy now, hard later. Choose.",
        "You've already survived every bad study day so far.",
        "Revision is where marks are made. Revise today.",
        "Stop negotiating with yourself. Start the timer.",
        "Progress, not perfection. Finish one more topic."
    )

    private val nudges = listOf(
        "Pando says: your book misses you.",
        "Pando says: one chapter, then we talk.",
        "Pando says: rest is nice, results are nicer.",
        "Pando says: the phone can wait, the exam can't.",
        "Pando says: you got this. Start with 10 minutes.",
        "Pando says: future you is cheering. Don't let them down.",
        "Pando says: small start, big score."
    )

    fun today(): String = list[LocalDate.now().dayOfYear % list.size]

    fun at(i: Int): String = list[i.mod(list.size)]

    fun nudge(seed: Int = 0): String = nudges[(LocalDate.now().dayOfYear + seed).mod(nudges.size)]
}
