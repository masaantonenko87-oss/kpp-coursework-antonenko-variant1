package ua.edu.nupp.kpp.client;

import javafx.concurrent.Task;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ImportEquipmentTask extends Task<Integer> {

    private static final Logger LOGGER = Logger.getLogger(ImportEquipmentTask.class.getName());

    @FunctionalInterface
    public interface EquipmentSender {
        void send(String name, String serialNumber, int criticality) throws Exception;
    }

    private final Path csvPath;
    private final EquipmentSender equipmentSender;

    public ImportEquipmentTask(Path csvPath, EquipmentSender equipmentSender) {
        this.csvPath = csvPath;
        this.equipmentSender = equipmentSender;
    }

    @Override
    protected Integer call() throws Exception {
        updateMessage("Перевірка CSV-файлу...");

        if (csvPath == null || !Files.exists(csvPath) || !Files.isRegularFile(csvPath)) {
            String msg = "CSV-файл не знайдено: " + csvPath;
            LOGGER.severe(msg);
            throw new IOException(msg);
        }

        List<String> lines = Files.readAllLines(csvPath, StandardCharsets.UTF_8);
        if (lines.isEmpty()) {
            String msg = "CSV-файл порожній: " + csvPath;
            LOGGER.severe(msg);
            throw new IllegalArgumentException(msg);
        }

        // Перевірка заголовка до відправки першого POST-запиту
        String headerLine = lines.get(0).trim();
        if (headerLine.startsWith("\uFEFF")) {
            headerLine = headerLine.substring(1).trim();
        }
        String[] header = headerLine.split(";", -1);
        if (header.length != 3
                || !(header[0].trim().equalsIgnoreCase("inventory_number")
                || header[0].trim().equalsIgnoreCase("serial_number"))
                || !header[1].trim().equalsIgnoreCase("name")
                || !header[2].trim().equalsIgnoreCase("criticality")) {
            String msg = "Некоректний заголовок CSV. Очікується: inventory_number;name;criticality";
            LOGGER.severe(msg);
            throw new IllegalArgumentException(msg);
        }

        int totalRows = lines.size() - 1;
        if (totalRows <= 0) {
            updateProgress(1, 1);
            updateMessage("У файлі немає рядків для імпорту.");
            return 0;
        }

        int importedCount = 0;
        updateProgress(0, totalRows);

        for (int i = 1; i < lines.size(); i++) {
            if (isCancelled()) {
                LOGGER.info("Імпорт обладнання скасовано користувачем на рядку " + i);
                updateMessage("Імпорт скасовано. Встигло додатися: " + importedCount);
                break;
            }

            int currentRow = i;
            updateProgress(currentRow - 1, totalRows);
            updateMessage("Обробка рядка " + currentRow + " з " + totalRows + "...");

            String rawLine = lines.get(i);
            if (rawLine == null || rawLine.isBlank()) {
                LOGGER.warning("Рядок " + (i + 1) + " порожній — пропущено.");
                updateProgress(currentRow, totalRows);
                continue;
            }

            String[] parts = rawLine.split(";", -1);
            if (parts.length != 3) {
                LOGGER.warning("Рядок " + (i + 1) + " має некоректну кількість колонок (" + parts.length + ") — пропущено.");
                updateProgress(currentRow, totalRows);
                continue;
            }

            String serialNumber = parts[0].trim();
            String name = parts[1].trim();
            String criticalityStr = parts[2].trim();

            if (serialNumber.isEmpty() || name.isEmpty()) {
                LOGGER.warning("Рядок " + (i + 1) + " містить порожній номер або назву — пропущено.");
                updateProgress(currentRow, totalRows);
                continue;
            }

            int criticality;
            try {
                criticality = Integer.parseInt(criticalityStr);
            } catch (NumberFormatException e) {
                LOGGER.warning("Рядок " + (i + 1) + ": некоректне число критичності '" + criticalityStr + "' — пропущено.");
                updateProgress(currentRow, totalRows);
                continue;
            }

            if (criticality < 1 || criticality > 100) {
                LOGGER.warning("Рядок " + (i + 1) + ": критичність " + criticality + " поза межами 1..100 — пропущено.");
                updateProgress(currentRow, totalRows);
                continue;
            }

            try {
                equipmentSender.send(name, serialNumber, criticality);
                importedCount++;
                LOGGER.info("Рядок " + (i + 1) + " успішно імпортовано: " + serialNumber + " (" + name + ")");
            } catch (IOException e) {
                LOGGER.log(Level.SEVERE, "Помилка з'єднання із сервером під час імпорту рядка " + (i + 1), e);
                throw e;
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Сервер відхилив рядок " + (i + 1) + " (" + serialNumber + "): " + e.getMessage());
            }

            updateProgress(currentRow, totalRows);
        }

        if (!isCancelled()) {
            updateProgress(totalRows, totalRows);
            updateMessage("Імпорт завершено. Додано записів: " + importedCount + " із " + totalRows);
        }

        return importedCount;
    }
}