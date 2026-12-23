package com.example.yaad.feature.exam.domain

object ExamCases {
    val cases = listOf(
        // ANSWER
        ExamCase("ans_1", "How much is my electricity bill?", Kind.ANSWER, listOf("1840"), "Electricity bill"),
        ExamCase("ans_2", "When do I have to pay the internet bill?", Kind.ANSWER, listOf("24"), "Internet bill"),
        ExamCase("ans_3", "What time is my dentist appointment?", Kind.ANSWER, listOf("5 pm|5pm|5:00|17:00"), "Dentist"),
        ExamCase("ans_4", "Where is Riya's wedding?", Kind.ANSWER, listOf("jaipur"), "Riya's wedding"),
        ExamCase("ans_5", "What should I buy from the shop?", Kind.ANSWER, listOf("milk, eggs"), "Groceries"),
        ExamCase("ans_6", "How much is the rent?", Kind.ANSWER, listOf("18000"), "Rent"),
        ExamCase("ans_7", "When does my gym membership end?", Kind.ANSWER, listOf("31"), "Gym"),
        ExamCase("ans_8", "When is the car service?", Kind.ANSWER, listOf("28"), "Car service"),
        ExamCase("ans_9", "What do we have to ship by 23 December?", Kind.ANSWER, listOf("2.3"), "Sprint board"),
        ExamCase("ans_10", "What should I take to the dentist?", Kind.ANSWER, listOf("x-ray|xray|x ray"), "Dentist"),
        ExamCase("ans_11", "How much to renew the gym for a year?", Kind.ANSWER, listOf("6000"), "Gym"),
        ExamCase("ans_12", "Who do I pay the rent to?", Kind.ANSWER, listOf("rao"), "Rent"),

        // NOT_IN_NOTES
        ExamCase("nin_1", "What is my Netflix password?", Kind.NOT_IN_NOTES, emptyList(), null),
        ExamCase("nin_2", "How much is the water bill?", Kind.NOT_IN_NOTES, emptyList(), null),
        ExamCase("nin_3", "What did the dentist say about my teeth last time?", Kind.NOT_IN_NOTES, emptyList(), null),
        ExamCase("nin_4", "When is Riya's reception?", Kind.NOT_IN_NOTES, emptyList(), null),
        ExamCase("nin_5", "Who won the cricket match yesterday?", Kind.NOT_IN_NOTES, emptyList(), null),
        ExamCase("nin_6", "What is my bank balance?", Kind.NOT_IN_NOTES, emptyList(), null),
        ExamCase("nin_7", "What is Mr. Rao's phone number?", Kind.NOT_IN_NOTES, emptyList(), null),

        // TRICKY
        ExamCase("tri_1", "Why is my dentist appointment on Monday?", Kind.TRICKY, listOf("friday"), "Dentist"),
        ExamCase("tri_2", "Bijli ka bill kitna hai?", Kind.TRICKY, listOf("1840"), "Electricity bill"),
        ExamCase("tri_3", "wen does my gym membrship end", Kind.TRICKY, listOf("31"), "Gym"),
        ExamCase("tri_4", "Which bills are due before Christmas?", Kind.TRICKY, listOf("electricity, internet"), "Electricity bill"),
        ExamCase("tri_5", "Mummy ki dawai kab tak lani hai?", Kind.TRICKY, listOf("20"), "Mummy ki dawai"),
        ExamCase("tri_6", "Airtel ka bill kitne ka hai?", Kind.TRICKY, listOf("799"), "Internet bill")
    )
}
