package domotic;

import java.util.Date;
import java.util.Calendar;

/**
 * Represents a medication with its quantity, expiration date, and related operations.
 * This class encapsulates all medication-related data and business logic.
 */
public class Medication {
    private final String name;
    private int quantity;
    private Date expirationDate;
    private boolean isExpired;

    /**
     * Creates a new medication instance.
     * @param name The name of the medication
     * @param quantity The initial quantity available
     * @param expirationDate The expiration date
     */
    public Medication(String name, int quantity, Date expirationDate) {
        this.name = name;
        this.quantity = quantity;
        this.expirationDate = expirationDate;
        this.isExpired = false;
    }

    /**
     * Creates a new medication with expiration date set to one year from now.
     * @param name The name of the medication
     * @param quantity The initial quantity available
     */
    public Medication(String name, int quantity) {
        this.name = name;
        this.quantity = quantity;
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.YEAR, 1);
        this.expirationDate = cal.getTime();
        this.isExpired = false;
    }

    /**
     * Checks if the medication is expired.
     * @return true if expired, false otherwise
     */
    public boolean isExpired() {
        return isExpired || (expirationDate != null && expirationDate.before(new Date()));
    }

    /**
     * Checks if the specified amount can be reduced from the current quantity.
     * @param amount Amount to check
     * @return true if reduction is possible and medication is not expired
     */
    public boolean canReduce(int amount) {
        return quantity >= amount && !isExpired();
    }

    /**
     * Reduces the quantity by the specified amount.
     * @param amount Amount to reduce
     * @return true if reduction was successful
     */
    public boolean reduce(int amount) {
        if (canReduce(amount)) {
            quantity -= amount;
            return true;
        }
        return false;
    }

    /**
     * Replenishes the medication with new quantity and expiration date.
     * @param newQuantity New quantity
     * @param newExpirationDate New expiration date
     */
    public void replenish(int newQuantity, Date newExpirationDate) {
        this.quantity = newQuantity;
        this.expirationDate = newExpirationDate;
        this.isExpired = false;
    }

    /**
     * Replenishes the medication with new quantity and expiration date set to one year from now.
     * @param newQuantity New quantity
     */
    public void replenish(int newQuantity) {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.YEAR, 1);
        replenish(newQuantity, cal.getTime());
    }

    /**
     * Resets the expired status and sets a new expiration date.
     */
    public void resetExpiration() {
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.YEAR, 1);
        this.expirationDate = cal.getTime();
        this.isExpired = false;
    }

    /**
     * Sets the medication as expired.
     */
    public void markAsExpired() {
        this.isExpired = true;
    }

    // Getters
    public String getName() {
        return name;
    }

    public int getQuantity() {
        return quantity;
    }

    public Date getExpirationDate() {
        return expirationDate;
    }

    // Setter for quantity (for direct manipulation if needed)
    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    @Override
    public String toString() {
        return String.format("Medication{name='%s', quantity=%d, expirationDate=%s, isExpired=%s}", 
                           name, quantity, expirationDate, isExpired());
    }
}