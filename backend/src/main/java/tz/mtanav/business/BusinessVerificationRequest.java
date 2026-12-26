package tz.mtanav.business;

import lombok.Data;

@Data
public class BusinessVerificationRequest {
    private String idType; // NIDA, TIN, SHOP_PHOTO
    private String idNumber;
    private String photoUrl;
    private Double latitude;
    private Double longitude;
}
