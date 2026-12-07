package com.example.pizzeriaapp.ui

import androidx.arch.core.executor.ArchTaskExecutor
import androidx.arch.core.executor.TaskExecutor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest

/**
 * Base de las pruebas de ViewModels en la JVM (sin emulador). LiveData exige el hilo principal de Android,
 * así que se reemplaza su ejecutor por uno inmediato (lo mismo que hace InstantTaskExecutorRule, sin agregar
 * la dependencia core-testing) y Dispatchers.Main por [despachador], con tiempo virtual.
 */
@OptIn(ExperimentalCoroutinesApi::class)
abstract class PruebaViewModel {

    protected val despachador: TestDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun prepararHiloPrincipal() {
        ArchTaskExecutor.getInstance().setDelegate(object : TaskExecutor() {
            override fun executeOnDiskIO(runnable: Runnable) = runnable.run()
            override fun postToMainThread(runnable: Runnable) = runnable.run()
            override fun isMainThread(): Boolean = true
        })
        Dispatchers.setMain(despachador)
    }

    @AfterTest
    fun restaurarHiloPrincipal() {
        Dispatchers.resetMain()
        ArchTaskExecutor.getInstance().setDelegate(null)
    }
}
