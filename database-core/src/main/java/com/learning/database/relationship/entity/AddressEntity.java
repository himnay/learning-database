package com.learning.database.relationship.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Target (inverse) side of OneToOne with UserEntity.
 * Address does NOT hold the FK — UserEntity does (address_id column).
 * mappedBy = "address" points at that field and makes the association bidirectional.
 * Without the field below it would be unidirectional: User knows its Address, not the reverse.
 */
@Entity
@Getter
@Setter
@Table(name = "jpa_address")
public class AddressEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String street;

    @Column(nullable = false)
    private String city;

    private String zip;

    // Bidirectional back-reference — inverse side uses mappedBy.
    // @JsonIgnore breaks the User → Address → User serialization cycle
    // This side can't be lazy: the address row doesn't say whether a user exists, so Hibernate
    // has to look. Loading N addresses on their own therefore runs N extra queries.
    @JsonIgnore
    @OneToOne(mappedBy = "address")
    private UserEntity user;
}
