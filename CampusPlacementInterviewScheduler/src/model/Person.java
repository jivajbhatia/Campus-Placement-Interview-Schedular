package model;

/**
 * Abstract base class representing a person in the placement system.
 * Demonstrates abstraction, encapsulation, constructors, and the 'this' keyword.
 * Subclasses: Student and Interviewer.
 */
public abstract class Person implements Identifiable {
    private int id;
    private String name;
    private String email;
    private String phone;

    protected Person() {
    }

    protected Person(int id, String name, String email, String phone) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
    }

    @Override
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    /**
     * Polymorphic method implemented differently by Student and Interviewer.
     */
    public abstract String getRoleSummary();

    @Override
    public String toString() {
        return String.format("ID=%d, Name='%s', Email='%s', Phone='%s'", id, name, email, phone);
    }
}
