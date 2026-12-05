package sk.couriermap.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.compose.viewModel
import sk.couriermap.AppContainer
import sk.couriermap.CourierMapApp

val CreationExtras.container: AppContainer
    get() = (this[APPLICATION_KEY] as CourierMapApp).container

@Composable
inline fun <reified VM : ViewModel> appViewModel(
    crossinline create: AppContainer.(SavedStateHandle) -> VM,
): VM = viewModel { container.create(createSavedStateHandle()) }
