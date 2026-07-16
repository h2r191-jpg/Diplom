package ru.example.cloudstorage.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String login;

    @Column(nullable = false, length = 60)
    private String passwordHash;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;
}