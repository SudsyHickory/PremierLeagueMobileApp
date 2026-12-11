package com.example.premierleagueapp.ui.components

import com.example.premierleagueapp.domain.model.Competition


data class Season(val startYear: Int, val endYear: Int)

fun Competition.toSeason(): Season = Season(seasonStartYear, seasonEndYear)
