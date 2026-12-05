package com.github.livingwithhippos.nullseek.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room3.Room
import com.github.livingwithhippos.nullseek.NullRootViewModel
import com.github.livingwithhippos.nullseek.core.data.database.NullDatabase
import com.github.livingwithhippos.nullseek.core.data.database.dao.ExternalServiceDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.ImdbFavouriteDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.IndexerDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.NullProviderDao
import com.github.livingwithhippos.nullseek.core.data.database.dao.StremioAddonDao
import com.github.livingwithhippos.nullseek.core.data.repository.BackupRepository
import com.github.livingwithhippos.nullseek.core.data.repository.BackupRepositoryImpl
import com.github.livingwithhippos.nullseek.core.data.repository.ExternalServiceRepository
import com.github.livingwithhippos.nullseek.core.data.repository.ExternalServiceRepositoryImpl
import com.github.livingwithhippos.nullseek.core.data.repository.IndexerRepository
import com.github.livingwithhippos.nullseek.core.data.repository.IndexerRepositoryImpl
import com.github.livingwithhippos.nullseek.core.data.repository.NullProviderRepository
import com.github.livingwithhippos.nullseek.core.data.repository.NullProviderRepositoryImpl
import com.github.livingwithhippos.nullseek.core.data.repository.StremioAddonRepository
import com.github.livingwithhippos.nullseek.core.data.repository.StremioAddonRepositoryImpl
import com.github.livingwithhippos.nullseek.core.data.stremio.AddonClient
import com.github.livingwithhippos.nullseek.core.data.stremio.AddonManager
import com.github.livingwithhippos.nullseek.core.data.stremio.AddonSearchHelper
import com.github.livingwithhippos.nullseek.core.domain.DebridService
import com.github.livingwithhippos.nullseek.core.domain.DebridServiceProvider
import com.github.livingwithhippos.nullseek.core.domain.ProviderKind
import com.github.livingwithhippos.nullseek.core.domain.realdebrid.RealDebridService
import com.github.livingwithhippos.nullseek.core.domain.torbox.TorboxService
import com.github.livingwithhippos.nullseek.core.utils.NetworkMonitor
import com.github.livingwithhippos.nullseek.data.remote.IndexerRemoteClient
import com.github.livingwithhippos.nullseek.data.remote.KodiRemoteClient
import com.github.livingwithhippos.nullseek.data.remote.VlcRemoteClient
import com.github.livingwithhippos.nullseek.data.repository.CacheChecker
import com.github.livingwithhippos.nullseek.data.repository.DownloadCreator
import com.github.livingwithhippos.nullseek.data.repository.ExternalServicesRepository
import com.github.livingwithhippos.nullseek.data.repository.IndexersRepository
import com.github.livingwithhippos.nullseek.data.repository.PreferencesRepository
import com.github.livingwithhippos.nullseek.ui.addons.AddonsViewModel
import com.github.livingwithhippos.nullseek.ui.externalservices.ExternalServicesViewModel
import com.github.livingwithhippos.nullseek.ui.externalservices.IndexersViewModel
import com.github.livingwithhippos.nullseek.ui.lists.ListsInvalidator
import com.github.livingwithhippos.nullseek.ui.lists.ListsViewModel
import com.github.livingwithhippos.nullseek.ui.lists.torrent.TorrentDetailViewModel
import com.github.livingwithhippos.nullseek.ui.lists.usenet.UsenetDetailViewModel
import com.github.livingwithhippos.nullseek.ui.lists.web.WebDownloadDetailViewModel
import com.github.livingwithhippos.nullseek.ui.newdownload.NewDownloadViewModel
import com.github.livingwithhippos.nullseek.ui.providers.ProvidersViewModel
import com.github.livingwithhippos.nullseek.ui.search.SearchViewModel
import com.github.livingwithhippos.nullseek.ui.settings.SettingsViewModel
import com.github.livingwithhippos.nullseek.ui.user.UserViewModel
import com.github.livingwithhippos.realdebrid.client.RealDebridClient
import com.github.livingwithhippos.realdebrid.network.RealDebridAuthState
import com.github.livingwithhippos.realdebrid.network.RealDebridClientConfig
import com.github.livingwithhippos.torbox.client.TorboxClient
import com.github.livingwithhippos.torbox.network.TorboxAuthState
import com.github.livingwithhippos.torbox.network.TorboxClientConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import org.koin.dsl.module
import org.koin.plugin.module.dsl.create
import org.koin.plugin.module.dsl.viewModel
import java.util.concurrent.TimeUnit

private fun networkModule(logLevel: String = "none") =
    module {
        single<TorboxClient> {
            TorboxClient.create(
                TorboxClientConfig(
                    logLevel = logLevel,
                ),
                TorboxAuthState(),
            )
        }

        single<RealDebridClient> {
            RealDebridClient.create(
                RealDebridClientConfig(
                    logLevel = logLevel,
                ),
                RealDebridAuthState(),
            )
        }

        single { TorboxService(get()) }
        single { RealDebridService(get()) }
        single {
            DebridServiceProvider(
                services =
                    mapOf<ProviderKind, DebridService>(
                        ProviderKind.TORBOX to get<TorboxService>(),
                        ProviderKind.REAL_DEBRID to get<RealDebridService>(),
                    ),
                repository = get(),
                tempFactory = ::tempService,
            )
        }

        single { AddonClient() }
    }

// separate clients, used to check tokens and by the widgets
private fun tempService(kind: ProviderKind): DebridService =
    when (kind) {
        ProviderKind.TORBOX -> TorboxService(TorboxClient.create(TorboxClientConfig(), TorboxAuthState()))
        ProviderKind.REAL_DEBRID -> RealDebridService(RealDebridClient.create(RealDebridClientConfig(), RealDebridAuthState()))
    }

private fun database(context: Context): NullDatabase =
    Room
        .databaseBuilder(
            context,
            NullDatabase::class.java,
            "null.db",
        ).fallbackToDestructiveMigration(dropAllTables = true)
        .build()

private fun providerDao(db: NullDatabase): NullProviderDao = db.provider()

private fun externalServiceDao(db: NullDatabase): ExternalServiceDao = db.externalService()

private fun indexerDao(db: NullDatabase): IndexerDao = db.indexer()

private fun stremioAddonDao(db: NullDatabase): StremioAddonDao = db.stremioAddon()

private fun imdbFavouriteDao(db: NullDatabase): ImdbFavouriteDao = db.imdbFavourite()

private fun indexerRepository(dao: IndexerDao): IndexerRepository = IndexerRepositoryImpl(dao)

private fun providerRepository(dao: NullProviderDao): NullProviderRepository = NullProviderRepositoryImpl(dao)

private fun externalServiceRepository(dao: ExternalServiceDao): ExternalServiceRepository = ExternalServiceRepositoryImpl(dao)

private fun stremioAddonRepository(dao: StremioAddonDao): StremioAddonRepository = StremioAddonRepositoryImpl(dao)

private fun backupRepository(
    providerDao: NullProviderDao,
    externalServiceDao: ExternalServiceDao,
    indexerDao: IndexerDao,
    stremioAddonDao: StremioAddonDao,
    imdbFavouriteDao: ImdbFavouriteDao,
    dataStore: DataStore<Preferences>,
    debridProvider: DebridServiceProvider,
): BackupRepository =
    BackupRepositoryImpl(
        providerDao = providerDao,
        externalServiceDao = externalServiceDao,
        indexerDao = indexerDao,
        stremioAddonDao = stremioAddonDao,
        imdbFavouriteDao = imdbFavouriteDao,
        dataStore = dataStore,
        debridProvider = debridProvider,
    )

private fun datastore(context: Context): DataStore<Preferences> =
    PreferenceDataStoreFactory.create(
        produceFile = { context.preferencesDataStoreFile("settings") },
    )

private val storageModule =
    module {
        single { create(::datastore) }

        single { create(::database) }

        single { create(::providerDao) }

        single { create(::providerRepository) }

        single { create(::externalServiceDao) }

        single { create(::externalServiceRepository) }

        single { create(::indexerDao) }

        single { create(::indexerRepository) }

        single { create(::stremioAddonDao) }

        single { create(::imdbFavouriteDao) }

        single { create(::stremioAddonRepository) }

        single { create(::backupRepository) }

        single {
            AddonManager(
                addonClient = get(),
                repository = get(),
            )
        }
    }

private fun repositoryModule(debug: Boolean = false) =
    module {
        single {
            OkHttpClient
                .Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .apply {
                    if (debug) {
                        addNetworkInterceptor(
                            HttpLoggingInterceptor().apply {
                                level = HttpLoggingInterceptor.Level.BODY
                            },
                        )
                    }
                }.build()
        }
        single { NetworkMonitor(get()) }
        single { KodiRemoteClient(get()) }
        single { VlcRemoteClient(get()) }
        single { ExternalServicesRepository(get(), get(), get()) }
        single { IndexerRemoteClient(get()) }
        single { IndexersRepository(get(), get()) }
        single { PreferencesRepository(get()) }
        single { DownloadCreator(get()) }
        single { CacheChecker(get()) }
        single { AddonSearchHelper(get()) }
        single { ListsInvalidator() }
    }

/** ViewModels shared by the mobile and TV apps. */
private val viewModelModule =
    module {
        viewModel<NullRootViewModel>()
        viewModel<ListsViewModel>()
        viewModel<NewDownloadViewModel>()
        viewModel<UserViewModel>()
        viewModel<TorrentDetailViewModel>()
        viewModel<WebDownloadDetailViewModel>()
        viewModel<UsenetDetailViewModel>()
        viewModel<SettingsViewModel>()
        viewModel<ExternalServicesViewModel>()
        viewModel<IndexersViewModel>()
        viewModel<ProvidersViewModel>()
        viewModel<SearchViewModel>()
        viewModel<AddonsViewModel>()
    }

fun appModule(debug: Boolean) =
    module {
        includes(networkModule(logLevel = if (debug) "body" else "none"))
        includes(storageModule)
        includes(repositoryModule(debug))
        includes(viewModelModule)
    }
