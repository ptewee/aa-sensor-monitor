package com.aasensormonitor

object AaSensorPatterns {
    val logLineRegex = Regex(
        "(?i)(CarSensor|gearhead|GearHead|GearSelection|GEAR_|gear.?select|" +
            "ParkingBrake|PARKING_BRAKE|parking.?brake|" +
            "PERF_VEHICLE_SPEED|VehicleSpeed|vehicle.?speed|car.?speed|SpeedData|" +
            "DrivingStatus|DrivingState|driving.?state|ux.?restriction|CarUxRestrictions|" +
            "NightMode|night.?mode|car.?driving|motion.?state|Location|GPS|" +
            "com\\.google\\.android\\.projection)",
    )

    data class SensorKind(val label: String, val regex: Regex)

    val sensorKinds = listOf(
        SensorKind("Speed", Regex("(?i)(PERF_VEHICLE_SPEED|VehicleSpeed|vehicle.?speed|SpeedData|car.?speed)")),
        SensorKind("Gear", Regex("(?i)(GearSelection|GEAR_|gear.?select|transmission)")),
        SensorKind("Park brake", Regex("(?i)(ParkingBrake|PARKING_BRAKE|parking.?brake)")),
        SensorKind("Driving", Regex("(?i)(DrivingStatus|DrivingState|driving.?state|CarUxRestrictions|ux.?restriction)")),
        SensorKind("Gearhead", Regex("(?i)(gearhead|projection\\.gearhead)")),
    )

    fun kindForLine(line: String): SensorKind? =
        sensorKinds.firstOrNull { it.regex.containsMatchIn(line) }
}