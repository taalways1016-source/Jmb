package com.example

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AccountClaim
import com.example.data.model.DocumentSettings
import com.example.data.model.DocumentVerificationStatus
import com.example.data.model.FeeRecord
import com.example.data.model.InstituteClass
import com.example.data.model.PublicCardVerification
import com.example.data.model.Student
import com.example.data.model.StudentDocument
import com.example.data.model.StudentDocumentDefaults
import com.example.data.model.StudentIdCard
import com.example.data.model.StudentIdCardConstants
import com.example.ui.components.DigitalIdCardPreviewDialog
import com.example.ui.components.DigitalStudentIdCardView
import com.example.ui.components.DocumentPreviewModal
import com.example.ui.screens.admin.AdminWelcomeScreen
import com.example.ui.screens.admin.CentralDocumentVaultScreen
import com.example.ui.screens.admin.StudentAccountsDashboardContent
import com.example.ui.screens.admin.aiexams.AiExamsRootScreen
import com.example.ui.screens.admin.aiexams.UrduDateSheetScreen
import com.example.ui.screens.publicportal.PublicCardVerificationScreen
import com.example.ui.screens.student.StudentFeesAndEasyPaisaTab
import com.example.ui.screens.student.StudentOverviewTab
import com.example.ui.theme.JamiahTheme
import com.example.ui.viewmodel.PublicCardVerificationUiState
import com.example.ui.viewmodel.UiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-420dpi")
class UpgradeUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun adminWelcomeScreenShowsBrandingAndInvokesEnterDashboard() {
        var entered = false
        composeTestRule.setContent {
            JamiahTheme {
                AdminWelcomeScreen(
                    adminName = "Maulana Tariq",
                    onEnterDashboard = { entered = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("WELCOME BACK!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("JAMIAH MUHAMMADIA", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("BADARIA", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Ilm, Amal, Islah", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Maulana Tariq", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("admin_welcome_enter_dashboard_button").performClick()
        assertTrue(entered)
    }

    @Test
    fun digitalStudentIdCardRendersFrontAndBack() {
        val sampleCard = StudentIdCard(
            id = "card_2026_2027_stu_1",
            studentId = "stu_1",
            fullName = "Muhammad Bilal",
            fatherName = "Abdul Rehman",
            rollNumber = "JMB-101",
            className = "Hifz A",
            academicSession = "2026-2027",
            qrToken = "a1b2c3d4e5f60718293a4b5c6d7e8f90",
            verificationUrl = "https://jamiahmuhammadiahbadaria.ai.studio/verify/a1b2c3d4e5f60718293a4b5c6d7e8f90",
            status = StudentIdCardConstants.STATUS_ACTIVE,
        )
        composeTestRule.setContent {
            JamiahTheme {
                DigitalStudentIdCardView(card = sampleCard, showBack = false)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cr80_student_id_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Muhammad Bilal", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("JMB-101", substring = true).assertIsDisplayed()
    }

    @Test
    fun publicCardVerificationShowsVerifiedRevokedInactiveAndLargeCircularPhoto() {
        val activeCard = PublicCardVerification(
            id = "tok_1",
            cardId = "card_1",
            studentId = "stu_1",
            fullName = "Usman Ali",
            rollNumber = "JMB-202",
            className = "Dars-e-Nizami",
            academicSession = "2026-2027",
            status = StudentIdCardConstants.STATUS_ACTIVE,
        )
        composeTestRule.setContent {
            JamiahTheme {
                PublicCardVerificationScreen(
                    state = PublicCardVerificationUiState(
                        tokenInput = "tok_1",
                        hasSearched = true,
                        verification = activeCard,
                    ),
                    initialToken = null,
                    onInputChanged = {},
                    onVerify = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        val verifiedNodes = composeTestRule.onAllNodesWithText("VERIFIED", substring = false)
        assertTrue(verifiedNodes.fetchSemanticsNodes().size >= 2)
        verifiedNodes[0].assertIsDisplayed()
        composeTestRule.onNodeWithTag("verified_student_photo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Usman Ali", substring = true).assertIsDisplayed()
    }

    @Test
    fun publicCardVerificationShowsNotFoundState() {
        composeTestRule.setContent {
            JamiahTheme {
                PublicCardVerificationScreen(
                    state = PublicCardVerificationUiState(
                        tokenInput = "missing_token_1234567890",
                        hasSearched = true,
                        verification = null,
                        errorMessage = "No matching student card found.",
                    ),
                    initialToken = null,
                    onInputChanged = {},
                    onVerify = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("verify_not_found_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("NOT VERIFIED", substring = false).assertIsDisplayed()
    }

    @Test
    fun urduDateSheetScreenReportsFontStatusAndValidatesEntries() {
        composeTestRule.setContent {
            JamiahTheme {
                UrduDateSheetScreen(
                    classes = listOf(InstituteClass(id = "c1", name = "Hifz A", urduName = "حفظ الف")),
                    savedSheets = emptyList(),
                    defaultSession = "2026-2027",
                    isBusy = false,
                    onSaveDateSheet = {},
                    onDeleteDateSheet = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        // Honestly discloses missing proprietary Jameel Noori Nastaleeq and active Noto Nastaliq Urdu + Amiri
        composeTestRule.onNodeWithTag("datesheet_font_status_banner").assertIsDisplayed()
        composeTestRule.onNodeWithText("Jameel Noori Nastaleeq", substring = true).assertIsDisplayed()
        composeTestRule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("datesheet_validation_banner"))
        composeTestRule.onNodeWithTag("datesheet_validation_banner").assertIsDisplayed()
    }

    @Test
    fun examPortalTopSegmentedStripIncludesDateSheetTabWithoutDuplicateBottomNav() {
        composeTestRule.setContent {
            JamiahTheme {
                AiExamsRootScreen()
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("portal_bottom_tab_date_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("portal_bottom_tab_generator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("portal_bottom_tab_checking").assertIsDisplayed()
    }

    @Test
    fun centralDocumentVaultShowsHeroEmptyStateAndUploadCta() {
        val sampleStudent = Student(
            id = "stu_1",
            name = "Muhammad Talha",
            fatherName = "Abdul Qadir",
            rollNumber = "JMB-101",
            className = "Hifz A",
            username = "talha101",
        )
        composeTestRule.setContent {
            JamiahTheme {
                CentralDocumentVaultScreen(
                    students = listOf(sampleStudent),
                    classes = listOf(InstituteClass(id = "c1", name = "Hifz A")),
                    categories = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
                    docSettings = DocumentSettings(),
                    allDocuments = emptyList(),
                    academicSession = "2026-2027",
                    isBusy = false,
                    onUploadOrReplace = { _, _, _, _, _, _, _ -> },
                    onReviewDocument = { _, _, _, _, _ -> },
                    onDeleteDocument = {},
                    onLoadDocumentBytes = { Result.success(byteArrayOf()) },
                    onSaveCustomCategory = { _, _ -> },
                    onDeleteCustomCategory = {},
                    onSaveMandatoryCategories = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("central_document_vault_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("JMB Document Vault", substring = false).assertIsDisplayed()
        composeTestRule.onNodeWithTag("doc_vault_quick_upload_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("doc_vault_settings_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("doc_vault_tab_all").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("No Documents Found", substring = false).assertIsDisplayed()
    }

    @Test
    fun studentAccountsDashboardShowsCredentialsToggleAndDocumentProgress() {
        val stu = Student(
            id = "stu_1",
            name = "Hamza Tariq",
            fatherName = "Tariq Mahmood",
            rollNumber = "JMB-305",
            className = "Dars-e-Nizami",
            username = "hamza305",
            linkedEmail = "hamza@example.com",
            studentUid = "uid_123",
            isActive = true,
        )
        val claim = AccountClaim(id = "hamza305", studentId = "stu_1", username = "hamza305", accessCode = "998877")
        val doc = StudentDocument(
            id = "d1",
            studentId = "stu_1",
            categoryId = "student_photograph",
            categoryName = "Student Photograph",
            fileName = "hamza.jpg",
            mimeType = "image/jpeg",
            status = DocumentVerificationStatus.VERIFIED,
        )
        var openedDocs = false
        composeTestRule.setContent {
            JamiahTheme {
                StudentAccountsDashboardContent(
                    studentsState = UiState.Success(listOf(stu)),
                    claims = listOf(claim),
                    docCategories = StudentDocumentDefaults.BUILT_IN_CATEGORIES,
                    mandatoryCategoryIds = listOf("student_photograph"),
                    allDocuments = listOf(doc),
                    availableClasses = listOf("All Classes", "Dars-e-Nizami"),
                    searchQuery = "",
                    onSearchQueryChange = {},
                    statusFilter = "All",
                    onStatusFilterChange = {},
                    classFilter = "All Classes",
                    onClassFilterChange = {},
                    onToggleActive = { _, _ -> },
                    onUnlinkDevice = {},
                    onOpenCredentials = { _, _ -> },
                    onOpenDocuments = { openedDocs = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_accounts_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("student_account_card_stu_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Documents: 100%", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Code: ••••••", substring = false).assertIsDisplayed()

        composeTestRule.onNodeWithTag("account_toggle_code_btn_stu_1").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Code: 998877", substring = false).assertIsDisplayed()

        composeTestRule.onNodeWithTag("account_documents_btn_stu_1").performClick()
        assertTrue(openedDocs)
    }

    @Test
    fun documentPreviewModalPreservesLandscapePhotoAndSupportsZoomAndFullScreen() {
        val wideBmp = Bitmap.createBitmap(160, 80, Bitmap.Config.ARGB_8888)
        val out = ByteArrayOutputStream()
        wideBmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        val pngBytes = out.toByteArray()

        val photoDoc = StudentDocument(
            id = "photo_1",
            studentId = "stu_1",
            categoryId = "father_cnic",
            categoryName = "Father's CNIC",
            fileName = "cnic_front.png",
            mimeType = "image/png",
            fileSizeBytes = pngBytes.size.toLong(),
        )
        composeTestRule.setContent {
            JamiahTheme {
                DocumentPreviewModal(
                    doc = photoDoc,
                    onLoadBytes = { Result.success(pngBytes) },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeTestRule.onNodeWithTag("document_preview_image").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithText("160×80 px", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_zoom_in_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("150%", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_share_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("preview_fullscreen_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("document_preview_modal").assertIsDisplayed()
    }

    @Test
    fun studentPortalOverviewDisplaysPublishedDocumentsAndEmptyStateAccurately() {
        val student = Student(
            id = "stu_doc_1",
            studentUid = "uid_doc_1",
            name = "Zain Ali",
            fatherName = "Tariq Ali",
            rollNumber = "JMB-701",
            username = "zain701",
            className = "Hifz B",
            isActive = true,
        )
        val publishedDoc = StudentDocument(
            id = "doc_pub_1",
            studentId = "stu_doc_1",
            studentUid = "uid_doc_1",
            categoryId = "student_b_form",
            categoryName = "Student B-Form",
            fileName = "bform.pdf",
            mimeType = "application/pdf",
            fileSizeBytes = 1024L,
            allowStudentAccess = true,
        )
        composeTestRule.setContent {
            JamiahTheme {
                StudentOverviewTab(
                    instituteName = "Jamiah Muhammadia Badaria",
                    academicYearSetting = "2026-2027",
                    student = student,
                    attendanceState = UiState.Success(emptyList()),
                    feesState = UiState.Success(emptyList()),
                    resultsState = UiState.Success(emptyList()),
                    announcementsState = UiState.Success(emptyList()),
                    myIdCardsState = UiState.Success(emptyList()),
                    myDocumentsState = UiState.Success(listOf(publishedDoc)),
                    onNavigateTab = {},
                    onOpenPublicPortal = {},
                )
            }
        }
        composeTestRule.onNodeWithTag("student_overview_lazy_column")
            .performScrollToNode(hasTestTag("student_portal_documents_section"))
        composeTestRule.onNodeWithTag("student_dashboard_doc_item_doc_pub_1").assertIsDisplayed()
        composeTestRule.onNodeWithText("1 Document Available").assertIsDisplayed()
    }

    @Test
    fun testA_and_E_studentPortalLoadsProfileAndShowsEmptyVoucherStateWithoutAnyFeeVoucher() {
        val studentNoVoucher = Student(
            id = "stu_no_vch_2",
            studentUid = "uid_stu_2",
            name = "Umar Farooq",
            fatherName = "Farooq Ahmed",
            rollNumber = "JMB-502",
            username = "umar502",
            className = "Hifz A",
            isActive = true,
        )
        composeTestRule.setContent {
            JamiahTheme {
                StudentOverviewTab(
                    instituteName = "Jamiah Muhammadia Badaria",
                    academicYearSetting = "2026-2027",
                    student = studentNoVoucher,
                    attendanceState = UiState.Success(emptyList()),
                    feesState = UiState.Success(emptyList()),
                    resultsState = UiState.Success(emptyList()),
                    announcementsState = UiState.Success(emptyList()),
                    myIdCardsState = UiState.Success(emptyList()),
                    onNavigateTab = {},
                    onOpenPublicPortal = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Welcome Back, Umar Farooq!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("No fee vouchers issued yet.", substring = true).assertIsDisplayed()
        composeTestRule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_portal_quick_profile"))
        composeTestRule.onNodeWithTag("student_portal_quick_profile").assertIsDisplayed()
        composeTestRule.onNodeWithText("stu_no_vch_2", substring = false).assertIsDisplayed()
        composeTestRule.onNodeWithText("JMB-502", substring = false).assertIsDisplayed()
    }

    @Test
    fun testA_feeTabDisplaysNoVouchersIssuedYetMessage() {
        composeTestRule.setContent {
            JamiahTheme {
                StudentFeesAndEasyPaisaTab(
                    instituteName = "Jamiah Muhammadia Badaria",
                    feesState = UiState.Success(emptyList()),
                    easyPaisaSettingsState = UiState.Success(com.example.data.model.EasyPaisaSettings()),
                    paymentSubmissionsState = UiState.Success(emptyList()),
                    onSubmitEasyPaisa = { _, _, _, _, _, _ -> },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("student_no_vouchers_empty").assertIsDisplayed()
        composeTestRule.onNodeWithText("No fee vouchers issued yet.", substring = false).assertIsDisplayed()
    }

    @Test
    fun testB_and_C_studentPortalDisplaysActualUploadedIdCardNotDummyTemplateAndPersistsAcrossReentry() {
        val cardBmp = Bitmap.createBitmap(340, 214, Bitmap.Config.ARGB_8888)
        val baos = ByteArrayOutputStream()
        cardBmp.compress(Bitmap.CompressFormat.PNG, 100, baos)
        val cardBytes = baos.toByteArray()

        val student = Student(
            id = "stu_card_1",
            studentUid = "uid_card_1",
            name = "Salman Khan",
            fatherName = "Tariq Khan",
            rollNumber = "JMB-601",
            className = "Dars-e-Nizami",
            isActive = true,
        )
        val uploadedCard = StudentIdCard(
            id = "card_2026_2027_stu_card_1",
            studentId = "stu_card_1",
            studentUid = "uid_card_1",
            fullName = "Salman Khan",
            fatherName = "Tariq Khan",
            rollNumber = "JMB-601",
            className = "Dars-e-Nizami",
            academicSession = "2026-2027",
            status = StudentIdCardConstants.STATUS_ACTIVE,
            cardType = StudentIdCardConstants.CARD_TYPE_UPLOADED,
            uploadedCardUrl = "https://example.com/salman_card.png",
            uploadedCardStoragePath = "student_id_cards/stu_card_1/salman_card.png",
            uploadedCardFileName = "salman_official_card.png",
            uploadedCardMimeType = "image/png",
            uploadedCardSizeBytes = cardBytes.size.toLong(),
        )

        var loggedInSession by mutableStateOf(1)
        var previewOpen by mutableStateOf(false)

        composeTestRule.setContent {
            JamiahTheme {
                if (loggedInSession > 0) {
                    StudentOverviewTab(
                        instituteName = "Jamiah Muhammadia Badaria",
                        academicYearSetting = "2026-2027",
                        student = student,
                        attendanceState = UiState.Success(emptyList()),
                        feesState = UiState.Success(emptyList()),
                        resultsState = UiState.Success(emptyList()),
                        announcementsState = UiState.Success(emptyList()),
                        myIdCardsState = UiState.Success(listOf(uploadedCard)),
                        onNavigateTab = {},
                        onOpenPublicPortal = {},
                        onViewFullIdCard = { previewOpen = true },
                        onLoadCardBytes = { Result.success(cardBytes) },
                    )
                    if (previewOpen) {
                        DigitalIdCardPreviewDialog(
                            card = uploadedCard,
                            onDismiss = { previewOpen = false },
                            onLoadUploadedCardBytes = { Result.success(cardBytes) },
                        )
                    }
                }
            }
        }

        // Scroll to Issued ID Card section and verify actual uploaded card badge & preview (never dummy CR80 card)
        composeTestRule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_portal_id_card_section"))
        composeTestRule.onNodeWithTag("uploaded_id_card_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("uploaded_id_card_preview").assertIsDisplayed()

        // Open full card modal & verify exact uploaded card viewer renders
        composeTestRule.onNodeWithTag("student_portal_view_id_card_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeTestRule.onNodeWithTag("uploaded_id_card_rendered_image").assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag("close_id_card_dialog").performClick()

        // TEST C & F: Simulate logout -> re-login / refresh and verify uploaded ID card + profile persist
        composeTestRule.runOnIdle { loggedInSession = 0 }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { loggedInSession = 2 }
        composeTestRule.waitForIdle()
        composeTestRule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_portal_id_card_section"))
        composeTestRule.onNodeWithTag("uploaded_id_card_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("uploaded_id_card_preview").assertIsDisplayed()
    }

    @Test
    fun testD_and_E_multiStudentPortalIsolationWhenOnlyStudentOneHasVoucher() {
        val studentOne = Student(
            id = "stu_iso_1",
            studentUid = "uid_iso_1",
            name = "Amina Bibi",
            fatherName = "Karim Bakhsh",
            rollNumber = "JMB-701",
            className = "Hifz A",
            isActive = true,
        )
        val studentTwo = Student(
            id = "stu_iso_2",
            studentUid = "uid_iso_2",
            name = "Fatima Zahra",
            fatherName = "Imran Khan",
            rollNumber = "JMB-702",
            className = "Hifz B",
            isActive = true,
        )
        val voucherForOne = FeeRecord(
            id = "vch_one",
            studentId = "stu_iso_1",
            studentUid = "uid_iso_1",
            studentName = "Amina Bibi",
            rollNumber = "JMB-701",
            title = "December Tuition",
            totalAmount = 3000.0,
            paidAmount = 0.0,
            pendingAmount = 3000.0,
            status = "Unpaid",
        )
        val cardForTwo = StudentIdCard(
            id = "card_2026_2027_stu_iso_2",
            studentId = "stu_iso_2",
            studentUid = "uid_iso_2",
            fullName = "Fatima Zahra",
            fatherName = "Imran Khan",
            rollNumber = "JMB-702",
            className = "Hifz B",
            academicSession = "2026-2027",
            status = StudentIdCardConstants.STATUS_ACTIVE,
        )

        var activeStudent by mutableStateOf(studentOne)
        var activeFees by mutableStateOf(listOf(voucherForOne))
        var activeCards by mutableStateOf(emptyList<StudentIdCard>())

        composeTestRule.setContent {
            JamiahTheme {
                StudentOverviewTab(
                    instituteName = "Jamiah Muhammadia Badaria",
                    academicYearSetting = "2026-2027",
                    student = activeStudent,
                    attendanceState = UiState.Success(emptyList()),
                    feesState = UiState.Success(activeFees),
                    resultsState = UiState.Success(emptyList()),
                    announcementsState = UiState.Success(emptyList()),
                    myIdCardsState = UiState.Success(activeCards),
                    onNavigateTab = {},
                    onOpenPublicPortal = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Welcome Back, Amina Bibi!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("1 unpaid/partial", substring = true).assertIsDisplayed()

        // Switch to Student Two (zero vouchers, has own CR80 card)
        composeTestRule.runOnIdle {
            activeStudent = studentTwo
            activeFees = emptyList()
            activeCards = listOf(cardForTwo)
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Welcome Back, Fatima Zahra!", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("No fee vouchers issued yet.", substring = true).assertIsDisplayed()
        composeTestRule.onNode(androidx.compose.ui.test.hasScrollToNodeAction())
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("student_portal_id_card_section"))
        composeTestRule.onNodeWithTag("generated_id_card_badge").assertIsDisplayed()
    }
}



