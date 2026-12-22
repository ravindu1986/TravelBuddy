package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.ProjectPriority
import com.example.domain.model.ProjectTaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Query("SELECT * FROM tours ORDER BY createdAt DESC")
    fun observeAllTours(): Flow<List<TourEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTour(tour: TourEntity): Long

    @Update
    suspend fun updateTour(tour: TourEntity)

    @Query("UPDATE tours SET currencySymbol = :currencySymbol WHERE id = :tourId")
    suspend fun updateTourCurrency(tourId: Long, currencySymbol: String)

    @Query("UPDATE tours SET startingPoint = :startingPoint, endingPoint = :endingPoint WHERE id = :tourId")
    suspend fun updateTourEndpoints(tourId: Long, startingPoint: String, endingPoint: String)

    @Query("UPDATE tours SET priority = :priority, priorityColorHex = :colorHex WHERE id = :tourId")
    suspend fun updateTourPriority(tourId: Long, priority: ProjectPriority, colorHex: Long)

    @Query("DELETE FROM tours WHERE id = :tourId")
    suspend fun deleteTour(tourId: Long)

    // Attendees
    @Query("SELECT * FROM attendees WHERE tourId = :tourId ORDER BY id ASC")
    fun observeAttendees(tourId: Long): Flow<List<AttendeeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendee(attendee: AttendeeEntity): Long

    @Query("DELETE FROM attendees WHERE id = :attendeeId")
    suspend fun deleteAttendee(attendeeId: Long)

    // Visiting places
    @Query("SELECT * FROM visiting_places WHERE tourId = :tourId ORDER BY sortOrder ASC, startDayOffset ASC, id ASC")
    fun observePlaces(tourId: Long): Flow<List<PlaceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlace(place: PlaceEntity): Long

    @Update
    suspend fun updatePlaces(places: List<PlaceEntity>)

    @Query("DELETE FROM visiting_places WHERE id = :placeId")
    suspend fun deletePlace(placeId: Long)

    // Itinerary stops / activities
    @Query("SELECT * FROM itinerary_items WHERE tourId = :tourId ORDER BY dayOffset ASC, timeLabel ASC, id ASC")
    fun observeItineraryItems(tourId: Long): Flow<List<ItineraryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItineraryItem(item: ItineraryItemEntity): Long

    @Query("UPDATE itinerary_items SET reminderMinutesBefore = :reminderMinutesBefore WHERE id = :itemId")
    suspend fun updateItineraryReminder(itemId: Long, reminderMinutesBefore: Int?)

    @Query("DELETE FROM itinerary_items WHERE id = :itemId")
    suspend fun deleteItineraryItem(itemId: Long)

    // Expenses + payers + shares
    @Query("SELECT * FROM expenses WHERE tourId = :tourId ORDER BY dayOffset ASC, createdAt DESC")
    fun observeExpenses(tourId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expense_payments WHERE expenseId IN (SELECT id FROM expenses WHERE tourId = :tourId)")
    fun observeExpensePayments(tourId: Long): Flow<List<ExpensePaymentEntity>>

    @Query("SELECT * FROM expense_shares WHERE expenseId IN (SELECT id FROM expenses WHERE tourId = :tourId)")
    fun observeExpenseShares(tourId: Long): Flow<List<ExpenseShareEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpensePayments(payments: List<ExpensePaymentEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenseShares(shares: List<ExpenseShareEntity>)

    @Query("DELETE FROM expense_payments WHERE expenseId = :expenseId")
    suspend fun deletePaymentsForExpense(expenseId: Long)

    @Query("DELETE FROM expense_shares WHERE expenseId = :expenseId")
    suspend fun deleteSharesForExpense(expenseId: Long)

    @Query("DELETE FROM expenses WHERE id = :expenseId")
    suspend fun deleteExpense(expenseId: Long)

    @Transaction
    suspend fun saveExpenseWithRelations(
        expense: ExpenseEntity,
        payments: List<ExpensePaymentEntity>,
        shares: List<ExpenseShareEntity>
    ): Long {
        val expId = insertExpense(expense)
        deletePaymentsForExpense(expId)
        deleteSharesForExpense(expId)
        insertExpensePayments(payments.map { it.copy(expenseId = expId) })
        insertExpenseShares(shares.map { it.copy(expenseId = expId) })
        return expId
    }

    // Contributions
    @Query("SELECT * FROM contributions WHERE tourId = :tourId ORDER BY dayOffset ASC, createdAt DESC")
    fun observeContributions(tourId: Long): Flow<List<ContributionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContribution(contribution: ContributionEntity): Long

    @Query("DELETE FROM contributions WHERE id = :contributionId")
    suspend fun deleteContribution(contributionId: Long)

    // Checklists
    @Query("SELECT * FROM checklist_items WHERE tourId = :tourId ORDER BY isCompleted ASC, createdAt DESC")
    fun observeChecklistItems(tourId: Long): Flow<List<ChecklistItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklistItem(item: ChecklistItemEntity): Long

    @Query("UPDATE checklist_items SET isCompleted = :completed WHERE id = :itemId")
    suspend fun updateChecklistCompleted(itemId: Long, completed: Boolean)

    @Query("DELETE FROM checklist_items WHERE id = :itemId")
    suspend fun deleteChecklistItem(itemId: Long)

    // Notes
    @Query("SELECT * FROM trip_notes WHERE tourId = :tourId ORDER BY isPinned DESC, updatedAt DESC")
    fun observeNotes(tourId: Long): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Query("UPDATE trip_notes SET isPinned = :pinned WHERE id = :noteId")
    suspend fun updateNotePinned(noteId: Long, pinned: Boolean)

    @Query("DELETE FROM trip_notes WHERE id = :noteId")
    suspend fun deleteNote(noteId: Long)

    // Category budget estimates
    @Query("SELECT * FROM category_budgets WHERE tourId = :tourId")
    fun observeCategoryBudgets(tourId: Long): Flow<List<CategoryBudgetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategoryBudget(budget: CategoryBudgetEntity): Long

    @Query("DELETE FROM category_budgets WHERE tourId = :tourId AND category = :category")
    suspend fun deleteCategoryBudget(tourId: Long, category: ExpenseCategory)

    @Query("DELETE FROM category_budgets WHERE tourId = :tourId")
    suspend fun clearCategoryBudgets(tourId: Long)

    // Detailed itemized budget estimates
    @Query("SELECT * FROM budget_estimate_items WHERE tourId = :tourId ORDER BY category ASC, dayOffset ASC, id ASC")
    fun observeBudgetEstimateItems(tourId: Long): Flow<List<BudgetEstimateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudgetEstimateItem(item: BudgetEstimateEntity): Long

    @Query("DELETE FROM budget_estimate_items WHERE id = :itemId")
    suspend fun deleteBudgetEstimateItem(itemId: Long)

    // Project management tasks & milestones
    @Query("SELECT * FROM project_tasks WHERE tourId = :tourId ORDER BY CASE status WHEN 'DONE' THEN 1 ELSE 0 END ASC, CASE priority WHEN 'CRITICAL' THEN 0 WHEN 'HIGH' THEN 1 WHEN 'MEDIUM' THEN 2 ELSE 3 END ASC, createdAt DESC")
    fun observeProjectTasks(tourId: Long): Flow<List<ProjectTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProjectTask(task: ProjectTaskEntity): Long

    @Query("UPDATE project_tasks SET status = :status WHERE id = :taskId")
    suspend fun updateProjectTaskStatus(taskId: Long, status: ProjectTaskStatus)

    @Query("DELETE FROM project_tasks WHERE id = :taskId")
    suspend fun deleteProjectTask(taskId: Long)
}
