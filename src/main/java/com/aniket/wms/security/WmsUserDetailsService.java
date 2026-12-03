package com.aniket.wms.security;

import com.aniket.wms.domain.entity.User;
import com.aniket.wms.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class WmsUserDetailsService implements UserDetailsService {

    private final UserRepository users;

    public WmsUserDetailsService(UserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        User user = users.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("No user found for email: " + email));
        return new WmsUserDetails(user);
    }
}
