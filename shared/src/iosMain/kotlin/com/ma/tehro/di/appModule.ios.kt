package com.ma.tehro.di

import app.cash.sqldelight.async.coroutines.synchronous
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import co.touchlab.sqliter.DatabaseConfiguration
import com.ma.tehro.common.STATION_COORDS_QUALIFIER
import com.ma.tehro.domain.line.Station
import com.ma.tehro.domain.map.MapStationCoordinate
import com.ma.tehro.domain.path.Place
import com.ma.tehro.services.IOSLocationClient
import com.ma.tehro.services.LocationClient
import com.ma.thero.db.TehroDatabase
import com.ma.thero.resources.Res
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.NSUserDefaultsSettings
import com.russhwolf.settings.coroutines.FlowSettings
import com.russhwolf.settings.coroutines.toFlowSettings
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.darwin.Darwin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import org.koin.core.module.Module
import org.koin.core.qualifier.named
import org.koin.dsl.module
import platform.Foundation.NSUserDefaults

@OptIn(ExperimentalSettingsApi::class)
actual val platformModule: Module
    get() = module {
        single<HttpClientEngine> { Darwin.create() }

        single<FlowSettings> {
            NSUserDefaultsSettings(NSUserDefaults.standardUserDefaults).toFlowSettings()
        }

        single<LocationClient> { IOSLocationClient() }

        single<Map<String, Station>> {
            val json: Json = get()
            runBlocking {
                val text = Res.readBytes("files/stations.json").decodeToString()
                json.decodeFromString<Map<String, Station>>(text)
            }
        }

        single<List<Place>> {
            val json: Json = get()
            val ioDispatcher: CoroutineDispatcher = get()

            runBlocking {
                withContext(ioDispatcher) {
                    val text = Res.readBytes("files/places.json").decodeToString()
                    json.decodeFromString(text)
                }
            }
        }

        single<Map<String, MapStationCoordinate>>(named(STATION_COORDS_QUALIFIER)) {
            val json: Json = get()
            val ioDispatcher: CoroutineDispatcher = get()

            runBlocking {
                withContext(ioDispatcher) {
                    try {
                        val jsonString = Res.readBytes("files/map_station_coords.json").decodeToString()
                        json.decodeFromString<Map<String, MapStationCoordinate>>(jsonString)
                    } catch (e: Exception) {
                        e.printStackTrace()
                        emptyMap()
                    }
                }
            }
        }

        single<SqlDriver> {
            NativeSqliteDriver(
                schema = TehroDatabase.Schema.synchronous(),
                name = "tehro.db",
                onConfiguration = { configuration ->
                    configuration.copy(
                        extendedConfig = DatabaseConfiguration.Extended(
                            foreignKeyConstraints = true
                        )
                    )
                }
            )
        }
    }
