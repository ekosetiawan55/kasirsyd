package com.poskelontong.app.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migrasi database. Semua perubahan skema bersifat ADDITIF — tidak ada tabel
 * atau kolom lama yang dihapus, sehingga data instalasi existing tetap utuh.
 *
 * Riwayat: repository hanya pernah merilis skema versi 3. Migrasi 1→3 dan 2→3
 * sengaja dibuat no-op untuk menghindari `fallbackToDestructiveMigration`
 * (yang akan menghapus seluruh data pengguna bila ada device lawas).
 */
object Migrations {

    val MIGRATION_1_3 = object : Migration(1, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Skema v1/v2 tidak pernah dirilis; jangan menghapus data.
        }
    }

    val MIGRATION_2_3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Skema v2 tidak pernah dirilis; jangan menghapus data.
        }
    }

    /** v3 → v4: audit trail pembatalan transaksi + kaitan sesi kas. */
    val MIGRATION_3_4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transactions ADD COLUMN cancelReason TEXT")
            db.execSQL("ALTER TABLE transactions ADD COLUMN cancelledAt INTEGER")
            db.execSQL("ALTER TABLE transactions ADD COLUMN cashSessionId INTEGER")
            db.execSQL("ALTER TABLE transactions ADD COLUMN customerName TEXT")
        }
    }

    /**
     * v4 → v5: simpan snapshot harga modal per item transaksi.
     * Laba historis dihitung dari nilai saat transaksi, bukan harga modal produk terkini.
     * Item lama diisi dari harga modal produk saat migrasi dijalankan.
     */
    val MIGRATION_4_5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE transaction_items ADD COLUMN costPrice INTEGER NOT NULL DEFAULT 0")
            db.execSQL(
                "UPDATE transaction_items SET costPrice = COALESCE(" +
                    "(SELECT p.costPrice FROM products p WHERE p.id = transaction_items.productId), 0)"
            )
        }
    }

    val ALL = arrayOf(MIGRATION_1_3, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
}
