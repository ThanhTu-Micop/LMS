package com.library.model;

import com.library.model.enums.CopyStatus;
import com.library.model.enums.LoanStatus;
import com.library.model.enums.MemberStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Identity rules shared by every persisted entity.
 *
 * <p>Saved entities compare by primary key. Unsaved entities ({@code id == null}) must not
 * compare equal to a different unsaved instance, so they can be used safely in sets and maps.
 */
class EntityIdentityTest {

    @Test
    void unsavedEntitiesUseIdentityAndPersistedEntitiesUseId() {
        assertAll(
                () -> assertUnsavedIdentity(
                        new Book(null, "978-IDENTITY-001", "Unsaved Book", 1, 1, 2020),
                        new Book(null, "978-IDENTITY-001", "Unsaved Book", 1, 1, 2020)),
                () -> assertUnsavedIdentity(
                        new BookCopy(null, 1, "IDENTITY-CP-001", CopyStatus.AVAILABLE),
                        new BookCopy(null, 1, "IDENTITY-CP-001", CopyStatus.AVAILABLE)),
                () -> assertUnsavedIdentity(
                        new Loan(null, 1, 1, LocalDate.of(2026, 1, 1),
                                LocalDate.of(2026, 1, 15), null, LoanStatus.ACTIVE),
                        new Loan(null, 1, 1, LocalDate.of(2026, 1, 1),
                                LocalDate.of(2026, 1, 15), null, LoanStatus.ACTIVE)),
                () -> assertUnsavedIdentity(
                        new Member(null, "M-IDENTITY-001", "Unsaved Member", "identity@test.com",
                                MemberStatus.ACTIVE),
                        new Member(null, "M-IDENTITY-001", "Unsaved Member", "identity@test.com",
                                MemberStatus.ACTIVE)),
                () -> assertUnsavedIdentity(new Author(null, "Unsaved Author"),
                        new Author(null, "Unsaved Author")),
                () -> assertUnsavedIdentity(new Category(null, "Unsaved Category"),
                        new Category(null, "Unsaved Category")),
                () -> assertUnsavedIdentity(new Publisher(null, "Unsaved Publisher"),
                        new Publisher(null, "Unsaved Publisher")),
                () -> assertPersistedEquality(
                        new Book(7, "978-IDENTITY-001", "Book", 1, 1, 2020),
                        new Book(7, "978-IDENTITY-999", "Another title", 2, 2, 2024)),
                () -> assertPersistedEquality(
                        new BookCopy(7, 1, "IDENTITY-CP-001", CopyStatus.AVAILABLE),
                        new BookCopy(7, 2, "IDENTITY-CP-002", CopyStatus.BORROWED)),
                () -> assertPersistedEquality(
                        new Loan(7, 1, 1, LocalDate.of(2026, 1, 1),
                                LocalDate.of(2026, 1, 15), null, LoanStatus.ACTIVE),
                        new Loan(7, 2, 2, LocalDate.of(2026, 2, 1),
                                LocalDate.of(2026, 2, 15), LocalDate.of(2026, 2, 10),
                                LoanStatus.RETURNED)),
                () -> assertPersistedEquality(
                        new Member(7, "M-IDENTITY-001", "Member", "identity@test.com",
                                MemberStatus.ACTIVE),
                        new Member(7, "M-IDENTITY-002", "Other Member", "other@test.com",
                                MemberStatus.INACTIVE)),
                () -> assertPersistedEquality(new Author(7, "Author"), new Author(7, "Other Author")),
                () -> assertPersistedEquality(new Category(7, "Category"), new Category(7, "Other Category")),
                () -> assertPersistedEquality(new Publisher(7, "Publisher"), new Publisher(7, "Other Publisher")));
    }

    private static void assertUnsavedIdentity(Object first, Object second) {
        assertAll(
                () -> assertEquals(first, first, "an unsaved entity must equal itself"),
                () -> assertNotEquals(first, second, "two unsaved entities must not be equal"),
                () -> assertEquals(System.identityHashCode(first), first.hashCode(),
                        "an unsaved entity must use its identity hash"));
    }

    private static void assertPersistedEquality(Object first, Object second) {
        assertAll(
                () -> assertEquals(first, second, "entities with the same id must be equal"),
                () -> assertEquals(first.hashCode(), second.hashCode(),
                        "equal entities must have the same hash code"));
    }
}
