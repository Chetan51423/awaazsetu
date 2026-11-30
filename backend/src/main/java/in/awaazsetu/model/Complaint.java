package in.awaazsetu.model;

import jakarta.persistence.*;
import java.time.Instant;

/** A ration (PDS) grievance prepared through voice. Reference numbers are SIMULATED. */
@Entity
@Table(name = "complaints")
public class Complaint {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String referenceNo;

    private String language;
    private String issueType;
    private String citizenName;
    private String district;
    private String village;
    private String shop;
    private String duration;
    private String cardLast4;

    @Column(length = 2000)
    private String originalStatement;

    @Column(length = 4000)
    private String letter;

    private String status;
    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getReferenceNo() { return referenceNo; }
    public void setReferenceNo(String v) { referenceNo = v; }
    public String getLanguage() { return language; }
    public void setLanguage(String v) { language = v; }
    public String getIssueType() { return issueType; }
    public void setIssueType(String v) { issueType = v; }
    public String getCitizenName() { return citizenName; }
    public void setCitizenName(String v) { citizenName = v; }
    public String getDistrict() { return district; }
    public void setDistrict(String v) { district = v; }
    public String getVillage() { return village; }
    public void setVillage(String v) { village = v; }
    public String getShop() { return shop; }
    public void setShop(String v) { shop = v; }
    public String getDuration() { return duration; }
    public void setDuration(String v) { duration = v; }
    public String getCardLast4() { return cardLast4; }
    public void setCardLast4(String v) { cardLast4 = v; }
    public String getOriginalStatement() { return originalStatement; }
    public void setOriginalStatement(String v) { originalStatement = v; }
    public String getLetter() { return letter; }
    public void setLetter(String v) { letter = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { status = v; }
    public Instant getCreatedAt() { return createdAt; }
}
