package com.example.yaad.feature.exam.domain

object ExamNotes {
    val notes = listOf(
        ExamNote(
            title = "Electricity bill",
            text = "BESCOM electricity bill. Amount due Rs 1840. Pay by 18 December 2026.",
            date = "2026-12-18",
            amount = 1840.0
        ),
        ExamNote(
            title = "Internet bill",
            text = "Airtel Xstream fiber. Rs 799 for December. Due on 24 December 2026.",
            date = "2026-12-24",
            amount = 799.0
        ),
        ExamNote(
            title = "Dentist",
            text = "Dr. Mehta's clinic. Cleaning on Friday, 8 January 2027 at 5 PM. Bring the old X-ray.",
            date = "2027-01-08",
            amount = null
        ),
        ExamNote(
            title = "Riya's wedding",
            text = "Riya and Kabir are getting married on 9 January 2027 at Sunder Mahal, Jaipur. Lunch at 1 PM.",
            date = "2027-01-09",
            amount = null
        ),
        ExamNote(
            title = "Sprint board",
            text = "Whiteboard: fix the login crash, add dark mode, ship version 2.3 by 23 December.",
            date = "2026-12-23",
            amount = null
        ),
        ExamNote(
            title = "Groceries",
            text = "Buy milk, eggs, atta and onions.",
            date = null,
            amount = null
        ),
        ExamNote(
            title = "Mummy ki dawai",
            text = "Mummy ki BP ki dawai khatam ho rahi hai. Refill by 20 December.",
            date = "2026-12-20",
            amount = null
        ),
        ExamNote(
            title = "Rent",
            text = "Rent Rs 18000 to Mr. Rao by the 5th of every month.",
            date = null,
            amount = 18000.0
        ),
        ExamNote(
            title = "Gym",
            text = "Gym membership ends on 31 December 2026. A one-year renewal costs Rs 6000.",
            date = "2026-12-31",
            amount = 6000.0
        ),
        ExamNote(
            title = "Car service",
            text = "10,000 km service booked at the Hyundai service centre on 28 December 2026 at 10 AM.",
            date = "2026-12-28",
            amount = null
        )
    )
}
