package com.openbravo.pos.purchases;

/**
 * Usuario (PEOPLE) utilizable como responsable de un pedido o de una recepcion.
 */
public class PeopleInfo {

    private String id;
    private String name;
    private boolean visible;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public boolean isVisible() { return visible; }
    public void setVisible(boolean visible) { this.visible = visible; }

    @Override
    public String toString() {
        return name == null ? id : name;
    }
}