
package com.fooddelivery.model;

public class Shop {

    private int shopId;
    private String shopName;
    private String description;
    private String streetAddress;
    private String suburb;
    private String city;

    // Default constructor
    public Shop() {
    }

    // Constructor
    public Shop(int shopId, String shopName,
                String description, String streetAddress,
                String suburb, String city) {

        this.shopId = shopId;
        this.shopName = shopName;
        this.description = description;
        this.streetAddress = streetAddress;
        this.suburb = suburb;
        this.city = city;
    }

    public int getShopId() {
        return shopId;
    }

    public void setShopId(int shopId) {
        this.shopId = shopId;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStreetAddress() {
        return streetAddress;
    }

    public void setStreetAddress(String streetAddress) {
        this.streetAddress = streetAddress;
    }

    public String getSuburb() {
        return suburb;
    }

    public void setSuburb(String suburb) {
        this.suburb = suburb;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }
}
