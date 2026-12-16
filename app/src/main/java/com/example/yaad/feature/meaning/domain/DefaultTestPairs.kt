package com.example.yaad.feature.meaning.domain

object DefaultTestPairs {
    val pairs = listOf(
        TestPair("Dentist at 5 on Friday", "Doctor visit this week", true),
        TestPair("Electricity bill due on the 18th", "Pay for the power before Friday", true),
        TestPair("Buy milk and eggs", "Grocery list", true),
        TestPair("Mummy ki dawai laani hai", "Buy Mom's medicine", true),
        TestPair("Dentist at 5 on Friday", "Grocery list", false),
        TestPair("Electricity bill due on the 18th", "Riya's wedding is on Friday", false),
        TestPair("Buy milk and eggs", "Fix the login crash", false),
        TestPair("Mummy ki dawai laani hai", "Electricity bill due on the 18th", false)
    )
}
