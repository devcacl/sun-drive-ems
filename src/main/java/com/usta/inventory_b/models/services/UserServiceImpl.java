package com.usta.inventory_b.models.services;

import com.usta.inventory_b.entities.UserEntity;
import com.usta.inventory_b.exceptions.ResourceNotFoundException;
import com.usta.inventory_b.models.daos.UserDao;
import com.usta.inventory_b.security.PasswordHashes;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class UserServiceImpl implements UserService{

    private final UserDao userDao;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserDao userDao, PasswordEncoder passwordEncoder) {
        this.userDao = userDao;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<UserEntity> listAllUsers() {
        return userDao.findAll();
    }

    @Override
    public UserEntity findByCedula(Long cedula) {
        return userDao.findById(cedula)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    /**
     * Saves the user and hashes the password when it is still plain text. A value that is
     * already a BCrypt hash (for example, when an edit keeps the old password) is left as is,
     * so it is never hashed twice.
     */
    @Override
    public UserEntity save(UserEntity user) {
        if (user.getEmail() != null) {
            user.setEmail(user.getEmail().trim().toLowerCase());
        }
        if (!PasswordHashes.isBcrypt(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        return userDao.save(user);
    }

    @Override
    public UserEntity findByEmail(String email) {
        return userDao.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    @Override
    public boolean existsByEmail(String email) {
        return email != null && userDao.existsByEmailIgnoreCase(email.trim());
    }

    @Override
    public void delete(Long cedula) {
        userDao.deleteById(cedula);
    }

    @Override
    public UserEntity toggleStatus(Long cedula) {
        UserEntity user = findByCedula(cedula);
        user.setEstadoUsuario(!user.isEstadoUsuario());
        return userDao.save(user);
    }
}
