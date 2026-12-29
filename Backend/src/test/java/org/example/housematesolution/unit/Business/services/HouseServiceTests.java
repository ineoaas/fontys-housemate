package org.example.housematesolution.unit.Business.services;

import org.example.housematesolution.Business.domain.House;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.exceptions.EmailAlreadyUsedException;
import org.example.housematesolution.Business.exceptions.HouseNotFoundException;
import org.example.housematesolution.Business.exceptions.InvalidLoginException;
import org.example.housematesolution.Business.repositories.HouseRepository;
import org.example.housematesolution.Business.repositories.UserRepository;
import org.example.housematesolution.Business.services.HouseService;
import org.example.housematesolution.Business.services.JoinCodeGenerator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class HouseServiceTests {

    private HouseRepository houseRepository;
    private UserRepository userRepository;
    private JoinCodeGenerator joinCodeGenerator;
    private HouseService houseService;

    private final House house = new House(UUID.randomUUID(), "Student House", "ABC123");

    @BeforeEach
    void setUp() {
        // Repositories and the random generator are mocked, so no database is needed and codes are predictable
        houseRepository = mock(HouseRepository.class);
        userRepository = mock(UserRepository.class);
        joinCodeGenerator = mock(JoinCodeGenerator.class);
        houseService = new HouseService(houseRepository, userRepository, joinCodeGenerator);
    }

    private House savedHouse() {
        ArgumentCaptor<House> captor = ArgumentCaptor.forClass(House.class);
        verify(houseRepository).save(captor.capture());
        return captor.getValue();
    }

    private User savedUser() {
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        return captor.getValue();
    }

    // ---------- createHouse ----------

    @Test
    void createHouse_newEmail_savesHouseWithGeneratedJoinCode() {
        when(joinCodeGenerator.generate()).thenReturn("ABC123");
        when(houseRepository.save(any(House.class))).thenReturn(house);

        houseService.createHouse("Student House", "Inci", "inci@example.com");

        House saved = savedHouse();
        assertThat(saved.getName()).isEqualTo("Student House");
        assertThat(saved.getJoinCode()).isEqualTo("ABC123");
    }

    @Test
    void createHouse_newEmail_savesCreatorAsMemberOfTheNewHouse() {
        when(joinCodeGenerator.generate()).thenReturn("ABC123");
        when(houseRepository.save(any(House.class))).thenReturn(house);

        houseService.createHouse("Student House", "Inci", "inci@example.com");

        User creator = savedUser();
        assertThat(creator.getName()).isEqualTo("Inci");
        assertThat(creator.getEmail()).isEqualTo("inci@example.com");
        assertThat(creator.getHouse().getId()).isEqualTo(house.getId());
    }

    @Test
    void createHouse_newEmail_returnsCreatorAsSavedByRepository() {
        User stored = new User(UUID.randomUUID(), "Inci", "inci@example.com", house);
        when(joinCodeGenerator.generate()).thenReturn("ABC123");
        when(houseRepository.save(any(House.class))).thenReturn(house);
        when(userRepository.save(any(User.class))).thenReturn(stored);

        User result = houseService.createHouse("Student House", "Inci", "inci@example.com");

        assertThat(result).isSameAs(stored);
    }

    @Test
    void createHouse_emailAlreadyUsed_throwsAndSavesNothing() {
        when(userRepository.existsByEmail("inci@example.com")).thenReturn(true);

        assertThatThrownBy(() -> houseService.createHouse("Student House", "Inci", "inci@example.com"))
                .isInstanceOf(EmailAlreadyUsedException.class);

        verify(houseRepository, never()).save(any(House.class));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createHouse_generatedCodeIsTaken_savesHouseWithNextFreeCode() {
        // First code is already used by another house, second one is free
        when(joinCodeGenerator.generate()).thenReturn("TAKEN1", "FREE22");
        when(houseRepository.existsByJoinCode("TAKEN1")).thenReturn(true);
        when(houseRepository.save(any(House.class))).thenReturn(house);

        houseService.createHouse("Student House", "Inci", "inci@example.com");

        assertThat(savedHouse().getJoinCode()).isEqualTo("FREE22");
    }

    // ---------- joinHouse ----------

    @Test
    void joinHouse_validJoinCode_savesUserInThatHouse() {
        when(houseRepository.findByJoinCode("ABC123")).thenReturn(Optional.of(house));

        houseService.joinHouse("ABC123", "Justin", "justin@example.com");

        User joined = savedUser();
        assertThat(joined.getName()).isEqualTo("Justin");
        assertThat(joined.getEmail()).isEqualTo("justin@example.com");
        assertThat(joined.getHouse().getId()).isEqualTo(house.getId());
    }

    @Test
    void joinHouse_validJoinCode_returnsUserAsSavedByRepository() {
        User stored = new User(UUID.randomUUID(), "Justin", "justin@example.com", house);
        when(houseRepository.findByJoinCode("ABC123")).thenReturn(Optional.of(house));
        when(userRepository.save(any(User.class))).thenReturn(stored);

        User result = houseService.joinHouse("ABC123", "Justin", "justin@example.com");

        assertThat(result).isSameAs(stored);
    }

    @Test
    void joinHouse_joinCodeWithSpacesAndLowercase_findsHouseByCleanedCode() {
        when(houseRepository.findByJoinCode("ABC123")).thenReturn(Optional.of(house));

        houseService.joinHouse("  abc123 ", "Justin", "justin@example.com");

        assertThat(savedUser().getHouse().getId()).isEqualTo(house.getId());
    }

    @Test
    void joinHouse_unknownJoinCode_throwsAndSavesNothing() {
        when(houseRepository.findByJoinCode("WRONG")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> houseService.joinHouse("WRONG", "Justin", "justin@example.com"))
                .isInstanceOf(HouseNotFoundException.class);

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void joinHouse_emailAlreadyUsed_throwsAndSavesNothing() {
        when(houseRepository.findByJoinCode("ABC123")).thenReturn(Optional.of(house));
        when(userRepository.existsByEmail("justin@example.com")).thenReturn(true);

        assertThatThrownBy(() -> houseService.joinHouse("ABC123", "Justin", "justin@example.com"))
                .isInstanceOf(EmailAlreadyUsedException.class);

        verify(userRepository, never()).save(any(User.class));
    }

    // ---------- getHousemates ----------

    @Test
    void getHousemates_houseExists_returnsMembersInJoinOrder() {
        LocalDateTime firstDay = LocalDateTime.of(2026, 9, 1, 12, 0);
        User justin = new User(UUID.randomUUID(), "Justin", "justin@example.com", house, firstDay.plusDays(1), null);
        User inci = new User(UUID.randomUUID(), "Inci", "inci@example.com", house, firstDay, null);
        when(houseRepository.existsById(house.getId())).thenReturn(true);
        when(userRepository.findByHouseId(house.getId())).thenReturn(List.of(justin, inci));

        List<User> result = houseService.getHousemates(house.getId());

        assertThat(result).containsExactly(inci, justin);
    }

    @Test
    void getHousemates_houseDoesNotExist_throwsWithoutQueryingUsers() {
        when(houseRepository.existsById(house.getId())).thenReturn(false);

        assertThatThrownBy(() -> houseService.getHousemates(house.getId()))
                .isInstanceOf(HouseNotFoundException.class);

        verify(userRepository, never()).findByHouseId(any(UUID.class));
    }

    // ---------- login ----------

    private User member(String email, House home, LocalDateTime movedOutAt) {
        return new User(UUID.randomUUID(), "Inci", email, home, LocalDateTime.of(2026, 9, 1, 12, 0), movedOutAt);
    }

    @Test
    void login_emailAndJoinCodeMatch_returnsThatUser() {
        User inci = member("inci@example.com", house, null);
        when(userRepository.findByEmail("inci@example.com")).thenReturn(Optional.of(inci));

        User loggedIn = houseService.login("inci@example.com", "ABC123");

        assertThat(loggedIn.getId()).isEqualTo(inci.getId());
    }

    // Join codes are stored in capitals, so the same cleaning as joinHouse applies
    @Test
    void login_joinCodeWithSpacesAndLowercase_returnsThatUser() {
        User inci = member("inci@example.com", house, null);
        when(userRepository.findByEmail("inci@example.com")).thenReturn(Optional.of(inci));

        User loggedIn = houseService.login("inci@example.com", "  abc123 ");

        assertThat(loggedIn.getId()).isEqualTo(inci.getId());
    }

    @Test
    void login_emailWithSurroundingSpaces_looksUpTrimmedEmail() {
        User inci = member("inci@example.com", house, null);
        when(userRepository.findByEmail("inci@example.com")).thenReturn(Optional.of(inci));

        User loggedIn = houseService.login(" inci@example.com ", "ABC123");

        assertThat(loggedIn.getId()).isEqualTo(inci.getId());
    }

    @Test
    void login_unknownEmail_throwsInvalidLogin() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> houseService.login("nobody@example.com", "ABC123"))
                .isInstanceOf(InvalidLoginException.class);
    }

    // Knowing another house's code must not let you into it
    @Test
    void login_joinCodeOfOtherHouse_throwsInvalidLogin() {
        when(userRepository.findByEmail("inci@example.com")).thenReturn(Optional.of(member("inci@example.com", house, null)));

        assertThatThrownBy(() -> houseService.login("inci@example.com", "XYZ789"))
                .isInstanceOf(InvalidLoginException.class);
    }

    // Unknown email and wrong code give the same message, so the response doesn't reveal which emails exist
    @Test
    void login_unknownEmailOrWrongCode_throwSameMessage() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("inci@example.com")).thenReturn(Optional.of(member("inci@example.com", house, null)));

        Throwable unknownEmail = catchThrowable(() -> houseService.login("nobody@example.com", "ABC123"));
        Throwable wrongCode = catchThrowable(() -> houseService.login("inci@example.com", "XYZ789"));

        assertThat(wrongCode).hasMessage(unknownEmail.getMessage());
    }

    @Test
    void login_userMovedOut_throwsInvalidLogin() {
        when(userRepository.findByEmail("inci@example.com"))
                .thenReturn(Optional.of(member("inci@example.com", house, LocalDateTime.of(2026, 11, 30, 12, 0))));

        assertThatThrownBy(() -> houseService.login("inci@example.com", "ABC123"))
                .isInstanceOf(InvalidLoginException.class);
    }

    @Test
    void login_anyInput_savesNothing() {
        when(userRepository.findByEmail("inci@example.com")).thenReturn(Optional.of(member("inci@example.com", house, null)));

        houseService.login("inci@example.com", "ABC123");

        verify(userRepository, never()).save(any(User.class));
        verify(houseRepository, never()).save(any(House.class));
    }
}
