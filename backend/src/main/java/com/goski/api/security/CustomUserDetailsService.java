package com.goski.api.security;

import com.goski.api.entity.Kullanici;
import com.goski.api.repository.KullaniciRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final KullaniciRepository kullaniciRepository;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Kullanici kullanici = kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Kullanıcı bulunamadı."));

        return User.builder()
                .username(kullanici.getEmail())
                .password(kullanici.getSifreHash())
                .authorities("ROLE_" + kullanici.getRol().name())
                .disabled(!Boolean.TRUE.equals(kullanici.getAktif()))
                .build();
    }
}
