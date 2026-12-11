package org.delcom.ifs25030springbootartchallenge.usecase;

import org.delcom.ifs25030springbootartchallenge.domain.PasswordHasher;
import org.delcom.ifs25030springbootartchallenge.domain.entity.User;
import org.delcom.ifs25030springbootartchallenge.domain.exception.EntityNotFoundException;
import org.delcom.ifs25030springbootartchallenge.domain.exception.ValidationException;
import org.delcom.ifs25030springbootartchallenge.domain.repository.IUserRepository;

import java.util.List;

/**
 * Use case pengelolaan profil dan daftar pengguna.
 */
public class UserUseCase {
    private final IUserRepository userRepository;

    public UserUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<User> listUsers() {
        return userRepository.findAll();
    }

    public User getUser(int id) throws EntityNotFoundException {
        return userRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna", id));
    }

    public User updateProfile(int userId, String fullName, String newPassword)
            throws EntityNotFoundException, ValidationException {
        User user = getUser(userId);
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong");
        }
        if (newPassword != null && !newPassword.isBlank() && newPassword.length() < 4) {
            throw new ValidationException("Password minimal 4 karakter");
        }
        user.changeFullName(fullName.trim());
        if (newPassword != null && !newPassword.isBlank()) {
            user.changePasswordHash(PasswordHasher.hash(newPassword));
        }
        userRepository.update(user);
        return user;
    }

    public User updatePhoto(int userId, String photoPath)
            throws EntityNotFoundException, ValidationException {
        if (photoPath == null || photoPath.isBlank()) {
            throw new ValidationException("Path foto tidak boleh kosong");
        }
        User user = getUser(userId);
        user.changePhotoPath(photoPath);
        userRepository.update(user);
        return user;
    }
}
