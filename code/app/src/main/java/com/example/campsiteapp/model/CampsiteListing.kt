package com.example.campsiteapp.model

data class CampsiteListing(
    val campsite: Campsite,
    val lottery: Lottery?
)

fun lotteryToShow(
    campsite: Campsite,
    lotteries: List<Lottery>,
    today: String
): Lottery? {
    val forCampsite = lotteries.filter {
        campsite.id in it.campsiteIds || it.campsite.id == campsite.id
    }

    return forCampsite.firstOrNull() { it.lotteryStartDate <= today && today <= it.lotteryEndDate }
        ?: forCampsite.filter { it.lotteryStartDate > today }.minByOrNull { it.lotteryStartDate }
}