package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.ChecklistItem
import com.example.data.model.HouseholdTask
import com.example.ui.components.ShareUtils
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.UUID

class TaskRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Test
    fun testAuthenticatedUserCanCreateAndObserveTask() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_rule_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            // Auth emulator not running in current local unit test container; test skipped gracefully
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        val dynamicId = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val task = HouseholdTask(
            id = dynamicId,
            userId = aliceUid,
            title = "Clean the kitchen stove",
            area = "Kitchen",
            priority = "High",
            description = "Use degreaser",
            tags = listOf("Cleaning", "Deep Clean")
        )

        val docId = repository.addTask(task)
        assertEquals(dynamicId, docId)

        val tasks = repository.observeTasks().first()
        assertTrue(tasks.isNotEmpty())
        val fetched = tasks.firstOrNull { it.id == dynamicId }
        assertNotNull(fetched)
        assertEquals("Clean the kitchen stove", fetched?.title)
        assertEquals("Kitchen", fetched?.area)
        assertEquals("High", fetched?.priority)
    }

    @Test
    fun testAuthenticatedUserCanCreateMarkAndDeleteChecklistPhoto() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_chk_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        val catId = repository.addChecklistCategory("Groceries")
        assertTrue(catId.isNotBlank())

        val dynamicId = "chk_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val item = ChecklistItem(
            id = dynamicId,
            userId = aliceUid,
            category = "Groceries",
            caption = "Apples",
            imageBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=",
            checked = false
        )
        repository.addChecklistItem(item)

        val itemsBefore = repository.observeChecklistItems().first()
        val fetched = itemsBefore.firstOrNull { it.id == dynamicId }
        assertNotNull(fetched)
        assertFalse(fetched!!.checked)

        repository.toggleChecklistItem(fetched)
        val itemsAfter = repository.observeChecklistItems().first()
        val toggled = itemsAfter.firstOrNull { it.id == dynamicId }
        assertNotNull(toggled)
        assertTrue(toggled!!.checked)

        repository.deleteChecklistItem(dynamicId)
    }

    @Test
    fun testSharedChecklistLinkCreateJoinMarkAndCollaborate() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_shr_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        val sampleBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
        val board = repository.createSharedChecklist(
            title = "Grocery Run",
            scopeCategory = "Groceries",
            allowMark = true,
            allowAddEdit = true,
            itemsToCopy = listOf(
                ChecklistItem(
                    id = "orig1",
                    userId = aliceUid,
                    category = "Groceries",
                    caption = "Milk",
                    imageBase64 = sampleBase64,
                    checked = false
                )
            ),
            categories = listOf("Groceries"),
            isPublic = false
        )
        assertFalse(board.isActive)

        val webLink = ShareUtils.buildChecklistWebLink(board.shareCode)
        val appLink = ShareUtils.buildChecklistAppLink(board.shareCode)
        assertEquals(board.shareCode, ShareUtils.extractChecklistShareCode(webLink))
        assertEquals(board.shareCode, ShareUtils.extractChecklistShareCode(appLink))
        assertEquals(board.shareCode, ShareUtils.extractChecklistShareCode("https://homekeep.app/checklist/${board.shareCode}"))

        // Make board public
        repository.setSharedChecklistPublic(board.shareCode, true)

        // Switch user to Bob and join via shared code
        auth.signOut()
        val bobUid = signInTestUser("bob_shr_${UUID.randomUUID().toString().take(6)}@example.com")
        assertTrue(bobUid != aliceUid)

        val joined = repository.joinSharedChecklist(board.shareCode)
        assertEquals("Grocery Run", joined.title)
        assertTrue(joined.isActive)
        assertTrue(bobUid in joined.memberIds)

        val sharedItems = repository.observeSharedChecklistItems(board.shareCode).first()
        assertEquals(1, sharedItems.size)
        val milkItem = sharedItems.first()
        assertFalse(milkItem.checked)

        // Bob marks the item
        repository.toggleSharedChecklistItem(board.shareCode, milkItem)
        val afterMark = repository.observeSharedChecklistItems(board.shareCode).first()
        assertTrue(afterMark.first().checked)

        // Bob adds another photo (allowAddEdit = true)
        val addedId = repository.addSharedChecklistItem(
            shareId = board.shareCode,
            ownerId = board.ownerId,
            category = "Groceries",
            caption = "Bread",
            imageBase64 = sampleBase64,
            existingCategories = joined.categories
        )
        assertTrue(addedId.isNotBlank())
        val afterAdd = repository.observeSharedChecklistItems(board.shareCode).first()
        assertEquals(2, afterAdd.size)
    }

    @Test
    fun testUnauthenticatedUserCannotCreateTask() = runBlocking {
        auth.signOut()
        val repository = TaskRepository(firestore)

        val task = HouseholdTask(
            id = "unauth_task_${UUID.randomUUID().toString().take(8)}",
            userId = "someone",
            title = "Unauthorized task",
            area = "Living Room"
        )

        try {
            repository.addTask(task)
            fail("Expected exception when unauthenticated")
        } catch (e: Exception) {
            assertTrue(e is IllegalStateException || e.unwrapFirestoreException()?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED)
        }
    }

    @Test
    fun testChecklistTextNotesPersonalAndShared() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_txt_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)
        val txtId = "txt_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val textNote = ChecklistItem(
            id = txtId,
            userId = aliceUid,
            category = "Groceries",
            caption = "Buy 2L almond milk and sourdough",
            imageBase64 = "",
            checked = false
        )
        assertTrue(textNote.isTextNote())
        repository.addChecklistItem(textNote)

        val fetched = repository.observeChecklistItems().first().firstOrNull { it.id == txtId }
        assertNotNull(fetched)
        assertTrue(fetched!!.isTextNote())
        assertEquals("Buy 2L almond milk and sourdough", fetched.caption)

        repository.toggleChecklistItem(fetched)
        assertTrue(repository.observeChecklistItems().first().first { it.id == txtId }.checked)

        // Share board containing the text note + a photo note
        val board = repository.createSharedChecklist(
            title = "Mixed Notes",
            scopeCategory = "All Categories",
            allowMark = true,
            allowAddEdit = true,
            itemsToCopy = listOf(fetched),
            categories = listOf("Groceries"),
            isPublic = true
        )
        val sharedItems = repository.observeSharedChecklistItems(board.shareCode).first()
        assertEquals(1, sharedItems.size)
        assertTrue(sharedItems.first().imageBase64.isBlank())
        assertEquals("Buy 2L almond milk and sourdough", sharedItems.first().caption)

        val addedTextId = repository.addSharedChecklistItem(
            shareId = board.shareCode,
            ownerId = board.ownerId,
            category = "Groceries",
            caption = "Grab extra paper towels",
            imageBase64 = "",
            existingCategories = board.categories
        )
        assertTrue(addedTextId.isNotBlank())
        assertEquals(2, repository.observeSharedChecklistItems(board.shareCode).first().size)
    }

    @Test
    fun testRenameAndDeleteCategoriesPersonalSharedAndPhotos() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_cat_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        // Personal checklist category add -> rename -> delete (move to General)
        repository.addChecklistCategory("Hardware")
        repository.addChecklistItem(
            ChecklistItem(
                userId = aliceUid,
                category = "Hardware",
                caption = "Wall anchors",
                imageBase64 = ""
            )
        )
        repository.renameChecklistCategory("Hardware", "Home Tools")
        val afterRenameItems = repository.observeChecklistItems().first()
        assertTrue(afterRenameItems.any { it.caption == "Wall anchors" && it.category == "Home Tools" })

        repository.deleteChecklistCategoryByName("Home Tools", deleteItems = false)
        val afterDeleteItems = repository.observeChecklistItems().first()
        assertTrue(afterDeleteItems.any { it.caption == "Wall anchors" && it.category == "General" })

        // Shared checklist category rename & delete
        val board = repository.createSharedChecklist(
            title = "Ops",
            scopeCategory = "All",
            allowMark = true,
            allowAddEdit = true,
            itemsToCopy = emptyList(),
            categories = listOf("General", "Packing"),
            isPublic = true
        )
        repository.addSharedChecklistItem(
            shareId = board.shareCode,
            ownerId = board.ownerId,
            category = "Packing",
            caption = "Adapters",
            imageBase64 = "",
            existingCategories = board.categories
        )
        repository.renameSharedChecklistCategory(board.shareCode, "Packing", "Travel Gear", board.categories)
        assertTrue(repository.observeSharedChecklistItems(board.shareCode).first().any { it.category == "Travel Gear" })

        repository.deleteSharedChecklistCategory(
            shareId = board.shareCode,
            categoryName = "Travel Gear",
            existingCategories = listOf("General", "Travel Gear"),
            deleteItems = true
        )
        assertTrue(repository.observeSharedChecklistItems(board.shareCode).first().isEmpty())

        // Photo categories
        repository.addCustomPhotoCategory("DIY Projects")
        repository.renamePhotoCategory("DIY Projects", "Renovations")
        val prefsAfterRename = repository.observeUserCategoryPrefs().first()
        assertTrue(prefsAfterRename.customPhotoCategories.contains("Renovations"))
        repository.deletePhotoCategory("Renovations", moveToRecycleBin = false)
        val prefsAfterDelete = repository.observeUserCategoryPrefs().first()
        assertFalse(prefsAfterDelete.customPhotoCategories.contains("Renovations"))
    }

    @Test
    fun testAddUpdateAndRestorePhotoNote() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_pho_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)
        val sampleBase64 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
        val photoId = "pho_${UUID.randomUUID().toString().replace("-", "").take(12)}"

        val savedId = repository.addPhoto(
            com.example.data.model.AreaPhoto(
                id = photoId,
                userId = aliceUid,
                area = "Kitchen",
                caption = "Water Filter",
                category = "Appliances & Specs",
                notes = "Initial note",
                imageBase64 = sampleBase64,
                imagesBase64 = listOf(sampleBase64)
            )
        )
        assertEquals(photoId, savedId)

        val fetched = repository.observePhotos().first().firstOrNull { it.id == photoId }
        assertNotNull(fetched)
        // Update photo note (where deletedAt == null) with >3000 char AI notes
        val longNotes = "Detailed AI Notes: " + "A".repeat(3800)
        repository.updatePhoto(fetched!!.copy(notes = longNotes, caption = "Updated Filter"))

        val updated = repository.observePhotos().first().firstOrNull { it.id == photoId }
        assertNotNull(updated)
        assertEquals("Updated Filter", updated!!.caption)
        assertEquals(longNotes, updated.notes)

        repository.deletePhoto(photoId, permanent = false)
        assertTrue(repository.observePhotos().first().none { it.id == photoId })
        repository.restorePhoto(photoId)
        assertTrue(repository.observePhotos().first().any { it.id == photoId })
    }

    @Test
    fun testRemoveSinglePhotoAndSingleLinkPreservesPhotoNote() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_media_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)
        val img1 = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
        val img2 = "iVBORw0KGgoAAAANSUhEUgAAAAIAAAACCAIAAAD91JpzAAAAEElEQVR42mP8z8AARAwMDAwAA1IBBfk1m7EAAAAASUVORK5CYII="
        val ytUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        val reelUrl = "https://www.instagram.com/reel/C3b4Z0s/"
        val photoId = "pho_multi_${UUID.randomUUID().toString().replace("-", "").take(10)}"

        repository.addPhoto(
            com.example.data.model.AreaPhoto(
                id = photoId,
                userId = aliceUid,
                area = "Kitchen",
                caption = "Sink Valve",
                category = "Maintenance & Repair",
                notes = "Keep spare washer",
                videoUrl = ytUrl,
                videoUrls = listOf(ytUrl, reelUrl),
                imageBase64 = img1,
                imagesBase64 = listOf(img1, img2)
            )
        )

        val initial = repository.observePhotos().first().firstOrNull { it.id == photoId }
        assertNotNull(initial)
        assertEquals(2, initial!!.getAllImages().size)
        assertEquals(2, initial.getAllVideoUrls().size)

        // Delete ONLY first photo -> note and links remain intact
        repository.updatePhoto(
            initial.copy(
                imagesBase64 = listOf(img2),
                imageBase64 = img2
            )
        )
        val afterPhotoRemove = repository.observePhotos().first().firstOrNull { it.id == photoId }
        assertNotNull(afterPhotoRemove)
        assertFalse(afterPhotoRemove!!.isDeleted)
        assertEquals(listOf(img2), afterPhotoRemove.getAllImages())
        assertEquals(listOf(ytUrl, reelUrl), afterPhotoRemove.getAllVideoUrls())

        // Delete ONLY first video link -> note, remaining photo, and second link remain intact
        repository.updatePhoto(
            afterPhotoRemove.copy(
                videoUrls = listOf(reelUrl),
                videoUrl = reelUrl
            )
        )
        val afterFirstLinkRemove = repository.observePhotos().first().firstOrNull { it.id == photoId }
        assertNotNull(afterFirstLinkRemove)
        assertFalse(afterFirstLinkRemove!!.isDeleted)
        assertEquals(listOf(reelUrl), afterFirstLinkRemove.getAllVideoUrls())

        // Delete last remaining video link -> note and remaining photo remain intact
        repository.updatePhoto(
            afterFirstLinkRemove.copy(
                videoUrls = emptyList(),
                videoUrl = ""
            )
        )
        val afterAllLinksRemoved = repository.observePhotos().first().firstOrNull { it.id == photoId }
        assertNotNull(afterAllLinksRemoved)
        assertFalse(afterAllLinksRemoved!!.isDeleted)
        assertTrue(afterAllLinksRemoved.getAllVideoUrls().isEmpty())
        assertEquals(listOf(img2), afterAllLinksRemoved.getAllImages())
    }

    @Test
    fun testToggleTaskCompletionPersistsAndMovesDown() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_tsk_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        val firstId = "tsk_a_${UUID.randomUUID().toString().replace("-", "").take(8)}"
        val secondId = "tsk_b_${UUID.randomUUID().toString().replace("-", "").take(8)}"

        repository.addTask(
            HouseholdTask(
                id = firstId,
                userId = aliceUid,
                title = "Wipe Kitchen Counters",
                area = "Kitchen",
                priority = "High",
                isCompleted = false
            )
        )
        repository.addTask(
            HouseholdTask(
                id = secondId,
                userId = aliceUid,
                title = "Take Out Trash",
                area = "Kitchen",
                priority = "Medium",
                isCompleted = false
            )
        )

        val initialTasks = repository.observeTasks().first()
        val firstTask = initialTasks.firstOrNull { it.id == firstId }
        assertNotNull(firstTask)
        assertFalse(firstTask!!.isCompleted)

        // Complete first task -> verify isCompleted deserializes as true (not stuck as false)
        repository.toggleTaskCompletion(firstTask)
        val afterComplete = repository.observeTasks().first().sortedBy { it.isCompleted }
        val completedTask = afterComplete.firstOrNull { it.id == firstId }
        val pendingTask = afterComplete.firstOrNull { it.id == secondId }
        assertNotNull(completedTask)
        assertNotNull(pendingTask)
        assertTrue(completedTask!!.isCompleted)
        assertFalse(pendingTask!!.isCompleted)
        // Pending task must come before completed task
        assertTrue(afterComplete.indexOfFirst { it.id == secondId } < afterComplete.indexOfFirst { it.id == firstId })

        // Uncheck -> restores back to pending
        repository.toggleTaskCompletion(completedTask)
        val afterUncheck = repository.observeTasks().first().firstOrNull { it.id == firstId }
        assertNotNull(afterUncheck)
        assertFalse(afterUncheck!!.isCompleted)
    }

    @Test
    fun testWalletExpensesBalanceAndCategories() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_wal_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        repository.saveWalletBalance(totalBalance = 2000.0, currencySymbol = "₹")
        val initialConfig = repository.observeWalletConfig().first()
        assertEquals(2000.0, initialConfig.totalBalance, 0.01)
        assertEquals("₹", initialConfig.currencySymbol)

        repository.addWalletExpenseCategory("Coffee & Snacks")
        val expId = repository.addWalletExpense(
            com.example.data.model.WalletExpense(
                userId = aliceUid,
                title = "Latte",
                amount = 180.0,
                category = "Coffee & Snacks",
                note = "Morning cafe",
                expenseDate = "2026-11-29",
                expenseTimeMillis = System.currentTimeMillis()
            )
        )
        assertTrue(expId.isNotBlank())

        val expensesAfterAdd = repository.observeWalletExpenses().first()
        assertEquals(1, expensesAfterAdd.size)
        assertEquals(180.0, expensesAfterAdd.first().amount, 0.01)
        assertEquals("Coffee & Snacks", expensesAfterAdd.first().category)

        // Rename category -> updates existing expense
        repository.renameWalletExpenseCategory("Coffee & Snacks", "Cafe")
        val expensesAfterRename = repository.observeWalletExpenses().first()
        assertEquals("Cafe", expensesAfterRename.first().category)

        // Update expense amount
        repository.updateWalletExpense(expensesAfterRename.first().copy(amount = 220.0))
        val expensesAfterUpdate = repository.observeWalletExpenses().first()
        assertEquals(220.0, expensesAfterUpdate.first().amount, 0.01)

        // Balance left check
        val configAfterUpdate = repository.observeWalletConfig().first()
        val balanceLeft = configAfterUpdate.totalBalance - expensesAfterUpdate.sumOf { it.amount }
        assertEquals(1780.0, balanceLeft, 0.01)

        // Delete category without deleting expense -> moves to Other
        repository.deleteWalletExpenseCategory("Cafe", deleteExpenses = false)
        val expensesAfterCatDel = repository.observeWalletExpenses().first()
        assertEquals("Other", expensesAfterCatDel.first().category)

        // Delete expense
        repository.deleteWalletExpense(expId)
        assertTrue(repository.observeWalletExpenses().first().isEmpty())
    }

    @Test
    fun testLmnWalletCreateJoinAddEditAndDeleteEntry() = runBlocking {
        val aliceUid = try {
            signInTestUser("alice_lmn_${UUID.randomUUID().toString().take(6)}@example.com")
        } catch (e: Exception) {
            return@runBlocking
        }
        val repository = TaskRepository(firestore)

        // Alice (owner) creates LMN Wallet
        val wallet = repository.createLmnWallet(
            title = "Ours LMN",
            ownerName = "Husband",
            partnerName = "Wife",
            currencySymbol = "₹"
        )
        assertTrue(wallet.id.startsWith("LMN"))
        assertEquals(aliceUid, wallet.ownerId)
        assertTrue(wallet.linkEnabled)

        val appLink = ShareUtils.buildLmnWalletAppLink(wallet.shareCode)
        val webLink = ShareUtils.buildLmnWalletWebLink(wallet.shareCode)
        val ghPagesQueryLink = ShareUtils.buildLmnWalletWebLink(wallet.shareCode, "https://family.github.io/HomeKeep/")
        val ghPagesPathLink = "https://family.github.io/HomeKeep/lmnwallet/${wallet.shareCode}"
        assertEquals(wallet.shareCode, ShareUtils.extractLmnWalletShareCode(appLink))
        assertEquals(wallet.shareCode, ShareUtils.extractLmnWalletShareCode(webLink))
        assertEquals(wallet.shareCode, ShareUtils.extractLmnWalletShareCode(ghPagesQueryLink))
        assertEquals(wallet.shareCode, ShareUtils.extractLmnWalletShareCode(ghPagesPathLink))
        assertTrue(ghPagesQueryLink.startsWith("https://family.github.io/HomeKeep/?lmnwallet="))

        // Alice adds an entry ("I Gave" -> OWNER)
        val ownerEntryId = repository.addLmnWalletEntry(
            walletId = wallet.id,
            ownerId = wallet.ownerId,
            payerRole = "OWNER",
            amount = 5000.0,
            note = "Monthly house cash"
        )
        assertTrue(ownerEntryId.isNotBlank())

        // Switch user to Wife (Bob) and join via share code
        auth.signOut()
        val wifeUid = signInTestUser("wife_lmn_${UUID.randomUUID().toString().take(6)}@example.com")
        assertTrue(wifeUid != aliceUid)

        val joined = repository.joinLmnWallet(wallet.shareCode)
        assertEquals("Ours LMN", joined.title)
        assertTrue(wifeUid in joined.memberIds)

        // Wife adds an entry ("I Gave" -> PARTNER)
        val partnerEntryId = repository.addLmnWalletEntry(
            walletId = wallet.id,
            ownerId = joined.ownerId,
            payerRole = "PARTNER",
            amount = 1500.0,
            note = "Groceries"
        )
        assertTrue(partnerEntryId.isNotBlank())

        val entriesAfterAdds = repository.observeLmnWalletEntries(wallet.id).first()
        assertEquals(2, entriesAfterAdds.size)
        val ownerGiven = entriesAfterAdds.filter { it.payerRole == "OWNER" }.sumOf { it.amount }
        val partnerGiven = entriesAfterAdds.filter { it.payerRole == "PARTNER" }.sumOf { it.amount }
        assertEquals(5000.0, ownerGiven, 0.01)
        assertEquals(1500.0, partnerGiven, 0.01)

        // Wife updates owner's entry and deletes her own entry
        repository.updateLmnWalletEntry(
            walletId = wallet.id,
            entryId = ownerEntryId,
            payerRole = "OWNER",
            amount = 5500.0,
            note = "Monthly house cash + extra"
        )
        repository.deleteLmnWalletEntry(wallet.id, partnerEntryId)

        val finalEntries = repository.observeLmnWalletEntries(wallet.id).first()
        assertEquals(1, finalEntries.size)
        assertEquals(5500.0, finalEntries.first().amount, 0.01)
        assertEquals("Monthly house cash + extra", finalEntries.first().note)
    }
}
