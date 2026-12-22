package com.gpm.finance.service;

import com.gpm.finance.client.UserContactRestClient;
import com.gpm.finance.domain.AclSid;
import com.gpm.finance.domain.OtExterne;
import com.gpm.finance.domain.OtExterneAutreResponsable;
import com.gpm.finance.domain.enumeration.AclPermission;
import com.gpm.finance.domain.enumeration.StatutOtExterne;
import com.gpm.finance.repository.OtExterneAutreResponsableRepository;
import com.gpm.finance.repository.OtExterneRepository;
import com.gpm.finance.security.AuthoritiesConstants;
import com.gpm.finance.security.SecurityUtils;
import com.gpm.finance.service.dto.OtExterneDTO;
import com.gpm.finance.service.dto.PhaseOtDTO;
import com.gpm.finance.service.mapper.OtExterneMapper;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Implementation for managing {@link OtExterne}.
 */
@Service
@Transactional
public class OtExterneService {

    private final Logger log = LoggerFactory.getLogger(OtExterneService.class);

    private final OtExterneRepository otExterneRepository;

    private final OtExterneMapper otExterneMapper;

    private static final String OBJECT_TYPE = "OTEXTERNE";

    private final AclUtilService aclUtilService;

    private final UserContactRestClient userContactRestClient;

    private final OtExterneAutreResponsableRepository otExterneAutreResponsableRepository;

    private final ModelPhaseOTService modelPhaseOTService;

    public OtExterneService(
        OtExterneRepository otExterneRepository,
        OtExterneMapper otExterneMapper,
        AclUtilService aclUtilService,
        UserContactRestClient userContactRestClient,
        OtExterneAutreResponsableRepository otExterneAutreResponsableRepository,
        ModelPhaseOTService modelPhaseOTService
    ) {
        this.otExterneRepository = otExterneRepository;
        this.otExterneMapper = otExterneMapper;
        this.aclUtilService = aclUtilService;
        this.userContactRestClient = userContactRestClient;
        this.otExterneAutreResponsableRepository = otExterneAutreResponsableRepository;
        this.modelPhaseOTService = modelPhaseOTService;
    }

    /**
     * Save a otExterne.
     *
     * @param otExterneDTO the entity to save.
     * @return the persisted entity.
     */
    public OtExterneDTO save(OtExterneDTO otExterneDTO) {
        log.debug("Request to save OtExterne : {}", otExterneDTO);
        OtExterne otExterne = otExterneMapper.toEntity(otExterneDTO);
        // Un nouvel OT externe est toujours créé avec le statut ACTIF,
        // quelle que soit la valeur (ou l'absence de valeur) envoyée par le frontend.
        otExterne.setStatut(StatutOtExterne.Brouillon);

        String currentLogin = SecurityUtils.getCurrentUserLogin().orElse("system");
        Instant now = Instant.now();
        otExterne.setCreatedAt(now.atZone(java.time.ZoneId.systemDefault()));
        otExterne.setCreatedBy(currentLogin);
        otExterne.setCreatedByUserLogin(currentLogin);
        otExterne.setUpdatedAt(now.atZone(java.time.ZoneId.systemDefault()));
        otExterne.setUpdatedBy(currentLogin);
        otExterne.setUpdatedByUserLogin(currentLogin);

        otExterne = otExterneRepository.save(otExterne);

        Long societeId = userContactRestClient.getSocieteId(otExterne.getAffaireId());

        // 1. Creator: READ + WRITE
        aclUtilService.grantOwner(OBJECT_TYPE, otExterne.getId(), currentLogin.toLowerCase());

        // 2. Company logistics contacts: READ
        List<String> matriculesToGrantPermissionLogistics = userContactRestClient.getMatriculesToGrantPermission("LOGISTIQUE", societeId);

        OtExterne finalotExterne = otExterne;
        matriculesToGrantPermissionLogistics.forEach(matricule ->
            aclUtilService.grantToUser(OBJECT_TYPE, finalotExterne.getId(), matricule.toLowerCase(), AclPermission.READ)
        );

        // 3. Company MANAGERS contacts: READ

        List<String> matriculesToGrantPermissionManagers = userContactRestClient.getMatriculesToGrantPermission("LOGISTIQUE", societeId);

        matriculesToGrantPermissionManagers.forEach(matricule ->
            aclUtilService.grantToUser(OBJECT_TYPE, finalotExterne.getId(), matricule.toLowerCase(), AclPermission.READ)
        );

        // 4. BON COMMANDE RESP : READ
        String responsaleMatricule = userContactRestClient.getMatriculeByContactSocieteId(finalotExterne.getResponsableId());
        aclUtilService.grantToUser(OBJECT_TYPE, finalotExterne.getId(), responsaleMatricule, AclPermission.READ);

        // 5. BON COMMANDE AUTRE RESP : READ
        List<Long> autresRespIds = otExterneAutreResponsableRepository
            .findByOtExterneId(finalotExterne.getId())
            .stream()
            .map(OtExterneAutreResponsable::getContactSocieteId)
            .collect(Collectors.toList());
        List<String> autresRespMatricules = userContactRestClient.getMatriculesByContactSocieteIds(autresRespIds);
        autresRespMatricules.forEach(matricule ->
            aclUtilService.grantToUser(OBJECT_TYPE, finalotExterne.getId(), matricule.toLowerCase(), AclPermission.READ)
        );

        return withPermissions(otExterneMapper.toDto(otExterne));
    }

    /**
     * Update a otExterne.
     *
     * @param otExterneDTO the entity to save.
     * @return the persisted entity.
     */
    public OtExterneDTO update(OtExterneDTO otExterneDTO) {
        log.debug("Request to update OtExterne : {}", otExterneDTO);
        assertWrite(otExterneDTO.getId()); // << ACL
        OtExterne otExterne = otExterneMapper.toEntity(otExterneDTO);

        String currentLogin = SecurityUtils.getCurrentUserLogin().orElse("system");
        otExterne.setUpdatedAt(Instant.now().atZone(java.time.ZoneId.systemDefault()));
        otExterne.setUpdatedBy(currentLogin);
        otExterne.setUpdatedByUserLogin(currentLogin);

        otExterne = otExterneRepository.save(otExterne);
        return withPermissions(otExterneMapper.toDto(otExterne));
    }

    /**
     * Partially update a otExterne.
     *
     * @param otExterneDTO the entity to update partially.
     * @return the persisted entity.
     */
    public Optional<OtExterneDTO> partialUpdate(OtExterneDTO otExterneDTO) {
        log.debug("Request to partially update OtExterne : {}", otExterneDTO);

        assertWrite(otExterneDTO.getId()); // << ACL

        return otExterneRepository
            .findById(otExterneDTO.getId())
            .map(existingOtExterne -> {
                otExterneMapper.partialUpdate(existingOtExterne, otExterneDTO);

                String currentLogin = SecurityUtils.getCurrentUserLogin().orElse("system");
                existingOtExterne.setUpdatedAt(Instant.now().atZone(java.time.ZoneId.systemDefault()));
                existingOtExterne.setUpdatedBy(currentLogin);
                existingOtExterne.setUpdatedByUserLogin(currentLogin);

                return existingOtExterne;
            })
            .map(otExterneRepository::save)
            .map(otExterneMapper::toDto)
            .map(this::withPermissions);
    }

    /**
     * Get all the otExternes.
     *
     * @param pageable the pagination information.
     * @return the list of entities.
     */
    @Transactional(readOnly = true)
    public Page<OtExterneDTO> findAll(StatutOtExterne statut, String search, List<Long> affaireIds, Pageable pageable) {
        log.debug("Request to get OtExternes statut={} search={}", statut, search);

        String statutParam = statut == null ? "" : statut.name();
        String term = search == null ? "" : search.trim();
        // IN () vide interdit : valeur sentinelle si aucune affaire ne correspond
        List<Long> ids = (affaireIds == null || affaireIds.isEmpty()) ? List.of(-1L) : affaireIds;

        // << ACL : bypass admin
        if (SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)) {
            return withPermissionsBatch(otExterneRepository.searchAll(statutParam, term, ids, pageable).map(otExterneMapper::toDto));
        }

        List<Long> sidIds = aclUtilService.getCurrentUserSids().stream().map(AclSid::getId).collect(Collectors.toList());
        if (sidIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return withPermissionsBatch(otExterneRepository.searchAccessible(statutParam, term, ids, sidIds, pageable).map(otExterneMapper::toDto));
    }

    private Page<OtExterneDTO> withPermissionsBatch(Page<OtExterneDTO> page) {
        List<OtExterneDTO> content = page.getContent();
        if (content.isEmpty()) {
            return page;
        }
        List<Long> ids = content.stream().map(OtExterneDTO::getId).filter(java.util.Objects::nonNull).collect(Collectors.toList());
        java.util.Map<Long, boolean[]> perms = aclUtilService.resolvePermissionsBatch(OBJECT_TYPE, ids);
        for (OtExterneDTO dto : content) {
            boolean[] flags = perms.get(dto.getId());
            if (flags != null) {
                dto.setCanRead(flags[0]);
                dto.setCanWrite(flags[1]);
            }
        }
        return page;
    }

    /**
     * Nombre d'OT par statut (respecte l'ACL) : { "Brouillon": 2, "Fin": 1 }.
     */
    @Transactional(readOnly = true)
    public java.util.Map<String, Long> countByStatut() {
        List<Object[]> rows;
        if (SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)) {
            rows = otExterneRepository.countGroupByStatut();
        } else {
            List<Long> sidIds = aclUtilService.getCurrentUserSids().stream().map(AclSid::getId).collect(Collectors.toList());
            if (sidIds.isEmpty()) {
                return java.util.Collections.emptyMap();
            }
            rows = otExterneRepository.countAccessibleGroupByStatut(sidIds);
        }
        return rows.stream().collect(Collectors.toMap(r -> ((StatutOtExterne) r[0]).name(), r -> (Long) r[1]));
    }

    /**
     * Get the otExternes of a given ModelPhaseOT (modeleOtId), filtered by reference, with ACL.
     */
    @Transactional(readOnly = true)
    public Page<OtExterneDTO> findByModeleOt(Long modeleOtId, String search, Pageable pageable) {
        log.debug("Request to get OtExternes by modeleOtId : {}", modeleOtId);
        String term = search == null ? "" : search.trim();

        if (SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)) {
            return otExterneRepository.findByModeleOtIdAndSearch(modeleOtId, term, pageable).map(otExterneMapper::toDto);
        }

        List<Long> sidIds = aclUtilService.getCurrentUserSids().stream().map(AclSid::getId).collect(Collectors.toList());
        if (sidIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return otExterneRepository
            .findAccessibleByModeleOtIdAndSearch(modeleOtId, term, sidIds, pageable)
            .map(otExterneMapper::toDto);
    }

    /**
     * Get the otExternes of a given Affaire (affaireId) and statut (defaults to ExecutionDesTravaux),
     * filtered by reference, with ACL.
     */
    @Transactional(readOnly = true)
    public Page<OtExterneDTO> findByAffaire(Long affaireId, StatutOtExterne statut, String search, Pageable pageable) {
        log.debug("Request to get OtExternes by affaireId : {}, statut : {}", affaireId, statut);
        StatutOtExterne effectiveStatut = statut != null ? statut : StatutOtExterne.ExecutionDesTravaux;
        String term = search == null ? "" : search.trim();

        if (SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN)) {
            return otExterneRepository
                .findByAffaireIdAndStatutAndSearch(affaireId, effectiveStatut, term, pageable)
                .map(otExterneMapper::toDto);
        }

        List<Long> sidIds = aclUtilService.getCurrentUserSids().stream().map(AclSid::getId).collect(Collectors.toList());
        if (sidIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return otExterneRepository
            .findAccessibleByAffaireIdAndStatutAndSearch(affaireId, effectiveStatut, term, sidIds, pageable)
            .map(otExterneMapper::toDto);
    }

    /**
     * Get the ordered PhaseOts attached to the ModelPhaseOT of the given OtExterne.
     */
    @Transactional(readOnly = true)
    public Optional<List<PhaseOtDTO>> findPhasesByOtExterneId(Long otExterneId) {
        log.debug("Request to get PhaseOts for OtExterne : {}", otExterneId);
        return otExterneRepository
            .findById(otExterneId)
            .map(ot -> ot.getModeleOtId() == null ? List.of() : modelPhaseOTService.findPhasesByModelId(ot.getModeleOtId()));
    }

    /**
     * Check whether the current user has WRITE permission (or ROLE_ADMIN) on the given OtExterne.
     */
    @Transactional(readOnly = true)
    public Optional<Boolean> canWrite(Long id) {
        log.debug("Request to check write permission on OtExterne : {}", id);
        if (!otExterneRepository.existsById(id)) {
            return Optional.empty();
        }
        boolean allowed =
            SecurityUtils.hasCurrentUserThisAuthority(AuthoritiesConstants.ADMIN) || aclUtilService.canWrite(OBJECT_TYPE, id);
        return Optional.of(allowed);
    }

    /**
     * Get one otExterne by id.
     *
     * @param id the id of the entity.
     * @return the entity.
     */
    @Transactional(readOnly = true)
    public Optional<OtExterneDTO> findOne(Long id) {
        log.debug("Request to get OtExterne : {}", id);
        return otExterneRepository.findById(id).map(otExterneMapper::toDto).map(this::withPermissions);
    }

    private OtExterneDTO withPermissions(OtExterneDTO dto) {
        dto.setCanRead(aclUtilService.canRead(OBJECT_TYPE, dto.getId()));
        dto.setCanWrite(aclUtilService.canWrite(OBJECT_TYPE, dto.getId()));
        return dto;
    }

    /**
     * Delete the otExterne by id.
     *
     * @param id the id of the entity.
     */
    public void delete(Long id) {
        log.debug("Request to delete OtExterne : {}", id);
        assertWrite(id); // << ACL
        otExterneRepository.deleteById(id);
    }

    private void assertWrite(Long id) {
        if (!aclUtilService.canWrite(OBJECT_TYPE, id)) {
            throw new AccessDeniedException("Pas d'accès en écriture à l'affaire " + id);
        }
    }

    private void assertCanChangeStatut(Long id) {
        boolean privileged = SecurityUtils.hasCurrentUserAnyOfAuthorities(
            AuthoritiesConstants.ADMIN,
            AuthoritiesConstants.CAN_ACTIVATE_OT_EXTERNE
        );
        if (!privileged && !aclUtilService.canWrite(OBJECT_TYPE, id)) {
            throw new AccessDeniedException("Pas d'accès en écriture à l'affaire " + id);
        }
    }

    public void changeStatut(String newStatut, Long otExterneId) {
        assertCanChangeStatut(otExterneId);
        OtExterne otExterne = otExterneRepository.findById(otExterneId).orElseThrow(() -> new RuntimeException("bonCommande not found"));

        otExterne.setStatut(StatutOtExterne.valueOf(newStatut));
        otExterne = otExterneRepository.save(otExterne);

        switch (newStatut) {
            case "ExecutionDesTravaux":
                aclUtilService.makeReadOnlyForAll(OBJECT_TYPE, otExterne.getId());
                applyAclOnConfirmation(otExterne);
                break;
            case "Fin":
                // everyone becomes READ only
                aclUtilService.makeReadOnlyForAll(OBJECT_TYPE, otExterne.getId());
                break;
            default:
                throw new RuntimeException("Statut invalide : " + newStatut);
        }
    }

    /**
     * ConfirmationCommande:
     *  - responsable + autres responsables get WRITE
     *  - creator is downgraded to READ only
     */
    private void applyAclOnConfirmation(OtExterne otExterne) {
        Long otExterneId = otExterne.getId();

        // Responsable: WRITE
        String responsableMatricule = userContactRestClient.getMatriculeByContactSocieteId(Long.valueOf(otExterne.getResponsableId()));
        aclUtilService.grantToUser(OBJECT_TYPE, otExterneId, responsableMatricule.toLowerCase(), AclPermission.WRITE);

        // Autres responsables: WRITE
        List<Long> autresRespIds = otExterneAutreResponsableRepository
            .findByOtExterneId(otExterneId)
            .stream()
            .map(OtExterneAutreResponsable::getContactSocieteId)
            .collect(Collectors.toList());
        List<String> autresRespMatricules = userContactRestClient.getMatriculesByContactSocieteIds(autresRespIds);
        autresRespMatricules.forEach(matricule ->
            aclUtilService.grantToUser(OBJECT_TYPE, otExterneId, matricule.toLowerCase(), AclPermission.WRITE)
        );

        //CLIENT READ
        String clientCode = userContactRestClient.getClientCode(otExterne.getClientId());
        aclUtilService.grantToUser(OBJECT_TYPE, otExterne.getId(), clientCode.toLowerCase(), AclPermission.READ);
    }
}
