package com.example.premierleagueapp.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId

/**
 * Strefa czasowa, w której ViewModele dzielą mecze na dni. Wstrzykiwana, a nie czytana
 * bezpośrednio, żeby testy mogły podać stałą strefę. Wspólna dla obu wariantów.
 */
@Module
@InstallIn(SingletonComponent::class)
object TimeModule {

    @Provides
    fun provideZoneId(): ZoneId = ZoneId.systemDefault()
}
