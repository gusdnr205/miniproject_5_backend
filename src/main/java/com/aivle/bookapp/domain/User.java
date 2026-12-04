package com.aivle.bookapp.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name="users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class User {
    @Id
    @JsonProperty(value="ID")
    private String userId;

    @Column
    @JsonProperty(value="USER_NM")
    private String userNm;

    @Column
    @JsonProperty(value="PASSWORD", access=JsonProperty.Access.WRITE_ONLY)
    private String password;

}
