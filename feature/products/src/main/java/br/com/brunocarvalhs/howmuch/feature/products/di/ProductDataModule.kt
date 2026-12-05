package br.com.brunocarvalhs.howmuch.feature.products.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import br.com.brunocarvalhs.howmuch.core.data.service.DataStoreStorageService
import br.com.brunocarvalhs.howmuch.core.domain.repository.ProductReader
import br.com.brunocarvalhs.howmuch.core.domain.services.ShareShoppingUseCase
import br.com.brunocarvalhs.howmuch.core.domain.services.StorageService
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ProductsUseCase
import br.com.brunocarvalhs.howmuch.core.domain.usecase.ShoppingClearPurchasedUseCase
import br.com.brunocarvalhs.howmuch.feature.products.data.repository.CameraModeRepositoryImpl
import br.com.brunocarvalhs.howmuch.feature.products.data.repository.CommonProductRepositoryImpl
import br.com.brunocarvalhs.howmuch.feature.products.data.repository.OpenFoodFactsCatalogRepository
import br.com.brunocarvalhs.howmuch.feature.products.data.repository.ProductRepositoryImpl
import br.com.brunocarvalhs.howmuch.feature.products.data.repository.ProductTrashRepositoryImpl
import br.com.brunocarvalhs.howmuch.feature.products.data.repository.RecipeRepositoryImpl
import br.com.brunocarvalhs.howmuch.feature.products.data.services.ShareShoppingUseCaseImpl
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.CameraModeRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.CommonProductRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductCatalogRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.ProductTrashRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.repository.RecipeRepository
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ProductsUseCaseImpl
import br.com.brunocarvalhs.howmuch.feature.products.domain.usecase.ShoppingClearPurchasedUseCaseImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Qualifier
import javax.inject.Singleton

/** The product camera's own Preferences DataStore (sdd-063: last camera mode). */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class CameraModeDataStore

@Module
@InstallIn(SingletonComponent::class)
abstract class ProductDataModule {

    @Binds
    @Singleton
    abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository

    // AD-011: same singleton also satisfies the segregated read-only port that
    // feature/shopping and feature/cart depend on instead of the full ProductRepository.
    @Binds
    @Singleton
    abstract fun bindProductReader(impl: ProductRepositoryImpl): ProductReader

    @Binds
    @Singleton
    abstract fun bindProductTrashRepository(impl: ProductTrashRepositoryImpl): ProductTrashRepository

    @Binds
    @Singleton
    abstract fun bindProductCatalogRepository(impl: OpenFoodFactsCatalogRepository): ProductCatalogRepository

    @Binds
    @Singleton
    abstract fun bindRecipeRepository(impl: RecipeRepositoryImpl): RecipeRepository

    @Binds
    @Singleton
    abstract fun bindCommonProductRepository(impl: CommonProductRepositoryImpl): CommonProductRepository

    // AD-011: contracts live in core/domain, impls stay here.
    @Binds
    abstract fun bindProductsUseCase(impl: ProductsUseCaseImpl): ProductsUseCase

    @Binds
    abstract fun bindShoppingClearPurchased(impl: ShoppingClearPurchasedUseCaseImpl): ShoppingClearPurchasedUseCase

    @Binds
    abstract fun bindShareShoppingUseCase(impl: ShareShoppingUseCaseImpl): ShareShoppingUseCase

    @Binds
    @Singleton
    internal abstract fun bindCameraModeRepository(impl: CameraModeRepositoryImpl): CameraModeRepository

    companion object {
        @Provides
        @Singleton
        @CameraModeDataStore
        fun provideCameraModeDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
            PreferenceDataStoreFactory.create(
                produceFile = { context.preferencesDataStoreFile("product_camera_prefs") }
            )

        @Provides
        @Singleton
        @CameraModeDataStore
        fun provideCameraModeStorageService(
            @CameraModeDataStore dataStore: DataStore<Preferences>
        ): StorageService = DataStoreStorageService(dataStore)
    }
}
