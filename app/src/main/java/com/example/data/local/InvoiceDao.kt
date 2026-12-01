package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface InvoiceDao {

  @Transaction
  @Query("SELECT * FROM invoices ORDER BY updatedAtMillis DESC, id DESC")
  fun getAllInvoicesWithItems(): Flow<List<InvoiceWithItems>>

  @Transaction
  @Query("SELECT * FROM invoices WHERE id = :id")
  suspend fun getInvoiceWithItemsById(id: Long): InvoiceWithItems?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertInvoice(invoice: InvoiceEntity): Long

  @Update
  suspend fun updateInvoice(invoice: InvoiceEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItems(items: List<InvoiceItemEntity>)

  @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
  suspend fun deleteItemsForInvoice(invoiceId: Long)

  @Query("DELETE FROM invoices WHERE id = :invoiceId")
  suspend fun deleteInvoiceById(invoiceId: Long)

  @Transaction
  suspend fun saveInvoiceWithItems(
    invoice: InvoiceEntity,
    items: List<InvoiceItemEntity>,
  ): Long {
    val invoiceId =
      if (invoice.id == 0L) {
        insertInvoice(invoice)
      } else {
        updateInvoice(invoice)
        deleteItemsForInvoice(invoice.id)
        invoice.id
      }
    val mappedItems = items.mapIndexed { idx, item -> item.copy(invoiceId = invoiceId, sortOrder = idx) }
    insertItems(mappedItems)
    return invoiceId
  }
}
