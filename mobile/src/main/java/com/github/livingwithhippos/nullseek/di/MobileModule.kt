package com.github.livingwithhippos.nullseek.di

import com.github.livingwithhippos.nullseek.NullViewModel
import com.github.livingwithhippos.nullseek.widget.TorboxWidgetRepository
import org.koin.dsl.module
import org.koin.plugin.module.dsl.viewModel

/** Mobile-only bindings. Shared repositories and ViewModels come from core's appModule(). */
fun mobileModule() =
    module {
        single {
            TorboxWidgetRepository(
                context = get(),
                dataStore = get(),
                providerRepository = get(),
                debridProvider = get(),
            )
        }
        viewModel<NullViewModel>()
    }
