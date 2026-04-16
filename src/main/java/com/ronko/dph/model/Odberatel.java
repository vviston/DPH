package com.ronko.dph.model;

import java.util.Objects;
import java.util.UUID;

public class Odberatel {

    private final String id;
    private String name;
    private String dic;

    public Odberatel(String name, String dic) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.dic = dic;
    }

    public Odberatel(String id, String name, String dic) {
        this.id = id;
        this.name = name;
        this.dic = dic;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDic() { return dic; }
    public void setDic(String dic) { this.dic = dic; }

    /** Zobrazení v ComboBoxu: "DevCors (CZ12345678)" */
    public String getDisplayName() {
        return name + " (" + dic + ")";
    }

    @Override
    public String toString() {
        return getDisplayName();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Odberatel other)) return false;
        return Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
