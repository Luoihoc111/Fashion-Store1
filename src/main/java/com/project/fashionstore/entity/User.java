package com.project.fashionstore.entity;

import com.project.fashionstore.base.BaseEntity;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class User extends BaseEntity implements UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fullname", length = 100)
    private String fullName;

    @Column(name = "phone_number", length = 10, nullable = false)
    private String phoneNumber;

    @Column(name = "password", length = 200, nullable = false)
    private String password;

    @Column(name = "is_active")
    private Boolean active = true;

    @Column(name = "date_of_birth")
    private Date dateOfBirth;

    @Column(name = "address", length = 200)
    private String address;

    @ManyToOne
    @JoinColumn(name = "role_id")
    private Role role;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    @Builder.Default
    private Set<Role> roles = new HashSet<>();

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        Set<GrantedAuthority> authorities = new HashSet<>();
        Set<Role> allRoles = new HashSet<>();
        if (role != null) {
            allRoles.add(role);
        }
        if (roles != null) {
            allRoles.addAll(roles);
        }
        for (Role r : allRoles) {
            if (r.getName() != null) {
                String roleName = r.getName().toUpperCase();
                String authority = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
                authorities.add(new SimpleGrantedAuthority(authority));
            }
            if (r.getPermissions() != null) {
                for (Permission p : r.getPermissions()) {
                    if (p.getName() != null) {
                        authorities.add(new SimpleGrantedAuthority(p.getName().toUpperCase()));
                    }
                }
            }
        }
        return authorities;
    }

    @Override
    public String getUsername() {
        return phoneNumber;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
