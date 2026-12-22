package com.gpm.finance.service.dto;

import com.gpm.finance.domain.enumeration.StatutOtExterne;
import java.io.Serializable;
import java.time.ZonedDateTime;
import java.util.Objects;
import javax.validation.constraints.*;

/**
 * A DTO for the {@link com.gpm.finance.domain.OtExterne} entity.
 */
public class OtExterneDTO implements Serializable {

    private Long id;

    @NotNull
    private String reference;

    private StatutOtExterne statut;

    /**
     * Cross-service FK → Affaire (projectService)
     */
    private Long affaireId;

    /**
     * Cross-service FK → Client (projectService)
     */
    private Long clientId;

    private ZonedDateTime createdAt;

    private ZonedDateTime updatedAt;

    private String createdBy;

    private String createdByUserLogin;

    private String updatedBy;

    private String updatedByUserLogin;

    private Long bonCommandeId;

    private String lieu;

    private Long responsableId;

    private Long modeleOtId;

    @NotNull
    private ZonedDateTime dateDebut;

    private boolean canWrite;
    private boolean canRead;

    public boolean isCanWrite() {
        return canWrite;
    }

    public void setCanWrite(boolean canWrite) {
        this.canWrite = canWrite;
    }

    public boolean isCanRead() {
        return canRead;
    }

    public void setCanRead(boolean canRead) {
        this.canRead = canRead;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public StatutOtExterne getStatut() {
        return statut;
    }

    public void setStatut(StatutOtExterne statut) {
        this.statut = statut;
    }

    public Long getAffaireId() {
        return affaireId;
    }

    public void setAffaireId(Long affaireId) {
        this.affaireId = affaireId;
    }

    public Long getClientId() {
        return clientId;
    }

    public void setClientId(Long clientId) {
        this.clientId = clientId;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(ZonedDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public ZonedDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(ZonedDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(String createdBy) {
        this.createdBy = createdBy;
    }

    public String getCreatedByUserLogin() {
        return createdByUserLogin;
    }

    public void setCreatedByUserLogin(String createdByUserLogin) {
        this.createdByUserLogin = createdByUserLogin;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public String getUpdatedByUserLogin() {
        return updatedByUserLogin;
    }

    public void setUpdatedByUserLogin(String updatedByUserLogin) {
        this.updatedByUserLogin = updatedByUserLogin;
    }

    public Long getBonCommandeId() {
        return bonCommandeId;
    }

    public void setBonCommandeId(Long bonCommandeId) {
        this.bonCommandeId = bonCommandeId;
    }

    public String getLieu() {
        return lieu;
    }

    public void setLieu(String lieu) {
        this.lieu = lieu;
    }

    public Long getResponsableId() {
        return responsableId;
    }

    public void setResponsableId(Long responsableId) {
        this.responsableId = responsableId;
    }

    public Long getModeleOtId() {
        return modeleOtId;
    }

    public void setModeleOtId(Long modeleOtId) {
        this.modeleOtId = modeleOtId;
    }

    public ZonedDateTime getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(ZonedDateTime dateDebut) {
        this.dateDebut = dateDebut;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OtExterneDTO)) {
            return false;
        }

        OtExterneDTO otExterneDTO = (OtExterneDTO) o;
        if (this.id == null) {
            return false;
        }
        return Objects.equals(this.id, otExterneDTO.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    // prettier-ignore
    @Override
    public String toString() {
        return "OtExterneDTO{" +
            "id=" + getId() +
            ", reference='" + getReference() + "'" +
            ", statut='" + getStatut() + "'" +
            ", affaireId=" + getAffaireId() +
            ", clientId=" + getClientId() +
            ", createdAt='" + getCreatedAt() + "'" +
            ", updatedAt='" + getUpdatedAt() + "'" +
            ", createdBy='" + getCreatedBy() + "'" +
            ", createdByUserLogin='" + getCreatedByUserLogin() + "'" +
            ", updatedBy='" + getUpdatedBy() + "'" +
            ", updatedByUserLogin='" + getUpdatedByUserLogin() + "'" +
            ", bonCommandeId=" + getBonCommandeId() +
            ", lieu='" + getLieu() + "'" +
            ", responsableId=" + getResponsableId() +
            ", modeleOtId=" + getModeleOtId() +
            ", dateDebut='" + getDateDebut() + "'" +
            "}";
    }
}
