package com.ronko.dph.service;

import com.ronko.dph.model.Odberatel;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Persistent storage for Odberatel (customer) records.
 * Stored in ~/.dph/odberatele.csv (id;name;dic per line).
 */
public class OdberatelRepository {

    private static final Path CONFIG_DIR = Path.of(System.getProperty("user.home"), ".dph");
    private static final Path DATA_FILE = CONFIG_DIR.resolve("odberatele.csv");
    private static final String SEPARATOR = ";";

    private static OdberatelRepository instance;

    private final List<Odberatel> odberatele = new ArrayList<>();

    private OdberatelRepository() {
        load();
    }

    public static OdberatelRepository getInstance() {
        if (instance == null) {
            instance = new OdberatelRepository();
        }
        return instance;
    }

    public List<Odberatel> getAll() {
        return Collections.unmodifiableList(odberatele);
    }

    public Optional<Odberatel> findByDic(String dic) {
        return odberatele.stream()
                .filter(o -> o.getDic().equalsIgnoreCase(dic))
                .findFirst();
    }

    public void save(Odberatel odberatel) {
        odberatele.removeIf(o -> o.getId().equals(odberatel.getId()));
        odberatele.add(odberatel);
        persist();
    }

    public void delete(String id) {
        odberatele.removeIf(o -> o.getId().equals(id));
        persist();
    }

    private void load() {
        if (!Files.exists(DATA_FILE)) {
            return;
        }
        try (var reader = new BufferedReader(new InputStreamReader(Files.newInputStream(DATA_FILE), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.strip();
                if (line.isEmpty()) continue;
                var parts = line.split(SEPARATOR, 3);
                if (parts.length == 3) {
                    odberatele.add(new Odberatel(parts[0], parts[1], parts[2]));
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to load odberatele: " + e.getMessage());
        }
    }

    private void persist() {
        try {
            if (!Files.exists(CONFIG_DIR)) {
                Files.createDirectories(CONFIG_DIR);
            }
            try (var writer = new BufferedWriter(new OutputStreamWriter(Files.newOutputStream(DATA_FILE), StandardCharsets.UTF_8))) {
                for (var o : odberatele) {
                    writer.write(escape(o.getId()) + SEPARATOR + escape(o.getName()) + SEPARATOR + escape(o.getDic()));
                    writer.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("Failed to persist odberatele: " + e.getMessage());
        }
    }

    /** Guard against accidental separator characters in values. */
    private String escape(String value) {
        return value == null ? "" : value.replace(SEPARATOR, ",");
    }
}
