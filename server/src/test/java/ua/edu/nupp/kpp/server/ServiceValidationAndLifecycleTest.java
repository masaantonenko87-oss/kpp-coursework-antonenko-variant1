package ua.edu.nupp.kpp.server;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ServiceValidationAndLifecycleTest {

    private final RequestService requestService = new RequestService();
    private final EquipmentService equipmentService = new EquipmentService();
    private final UserService userService = new UserService();
    private final CategoryService categoryService = new CategoryService();

    @Test
    @DisplayName("Дозволені послідовні переходи життєвого циклу заявки")
    void shouldAllowValidRequestLifecycleTransitions() {
        // Act & Assert
        assertTrue(requestService.isAllowedTransition(RequestState.NEW, RequestState.ASSIGNED));
        assertTrue(requestService.isAllowedTransition(RequestState.ASSIGNED, RequestState.IN_PROGRESS));
        assertTrue(requestService.isAllowedTransition(RequestState.IN_PROGRESS, RequestState.CLOSED));
    }

    @Test
    @DisplayName("Заборонені переходи станів заявки (перестрибування, повернення, null)")
    void shouldRejectInvalidOrNullRequestTransitions() {
        // Act & Assert
        assertFalse(requestService.isAllowedTransition(RequestState.NEW, RequestState.CLOSED));
        assertFalse(requestService.isAllowedTransition(RequestState.CLOSED, RequestState.NEW));
        assertFalse(requestService.isAllowedTransition(RequestState.IN_PROGRESS, RequestState.ASSIGNED));
        assertFalse(requestService.isAllowedTransition(null, RequestState.ASSIGNED));
        assertFalse(requestService.isAllowedTransition(RequestState.NEW, null));
    }

    @Test
    @DisplayName("Відхилення зміни стану заявки при передачі null")
    void shouldRejectChangeStateWhenNewStateIsNull() {
        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                requestService.changeState(1, null)
        );
    }

    @Test
    @DisplayName("Відхилення створення нової заявки зі статусом відмінним від NEW")
    void shouldRejectNewRequestWithNonNewStatus() {
        // Arrange
        Request request = new Request();
        request.setUrgency(50);
        request.setImpact(50);
        request.setStatus(RequestState.ASSIGNED);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                requestService.add(request)
        );
    }

    @Test
    @DisplayName("Відхилення заявки з некоректною терміновістю (> 100)")
    void shouldRejectRequestWithOutOfRangeUrgency() {
        // Arrange
        Request request = new Request();
        request.setUrgency(120);
        request.setImpact(40);
        request.setStatus(RequestState.NEW);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                requestService.add(request)
        );
    }

    @Test
    @DisplayName("Відхилення обладнання з порожньою назвою або критичністю поза межами 0..100")
    void shouldRejectEquipmentWithInvalidCriticalityOrEmptyName() {
        // Arrange
        Equipment invalidCriticalityEquipment = new Equipment();
        invalidCriticalityEquipment.setName("Сервер HP ProLiant");
        invalidCriticalityEquipment.setSerialNumber("SRV-001");
        invalidCriticalityEquipment.setCriticality(105);

        Equipment blankNameEquipment = new Equipment();
        blankNameEquipment.setName("   ");
        blankNameEquipment.setSerialNumber("SRV-002");
        blankNameEquipment.setCriticality(50);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                equipmentService.add(invalidCriticalityEquipment)
        );
        assertThrows(IllegalArgumentException.class, () ->
                equipmentService.add(blankNameEquipment)
        );
    }

    @Test
    @DisplayName("Відхилення користувача з некоректним форматом email")
    void shouldRejectUserWithInvalidEmail() {
        // Arrange
        User user = new User();
        user.setName("Іван Коваленко");
        user.setEmail("invalid-email-format");
        user.setRole("USER");

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                userService.add(user)
        );
    }

    @Test
    @DisplayName("Відхилення категорії з порожньою назвою")
    void shouldRejectCategoryWithBlankName() {
        // Arrange
        Category category = new Category();
        category.setName("");

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () ->
                categoryService.add(category)
        );
    }
}