package net.bradbal.teetimecaddie.core.storage

class StorageModule {
    fun providePlayerStorage(): PlayerStorage = PlayerStorage()

    fun providePlayerPhotoStorage(): PlayerPhotoStorage = PlayerPhotoStorage()

    fun provideGameStorage(): GameStorage = FirestoreGameStorage()
}
