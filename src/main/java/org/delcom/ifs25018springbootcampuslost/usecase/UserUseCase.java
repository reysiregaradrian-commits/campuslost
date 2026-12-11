package org.delcom.ifs25018springbootcampuslost.usecase;

import org.delcom.ifs25018springbootcampuslost.domain.PasswordHasher;
import org.delcom.ifs25018springbootcampuslost.domain.PhoneNumber;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.exception.EntityNotFoundException;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.delcom.ifs25018springbootcampuslost.domain.repository.IUserRepository;

import java.util.List;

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
                .orElseThrow(() -> new EntityNotFoundException(id));
    }

    /** Versi lama: nomor WhatsApp tidak diubah. */
    public User updateProfile(int userId, String fullName, String newPassword)
            throws EntityNotFoundException, ValidationException {
        return updateProfile(userId, fullName, newPassword, getUser(userId).getPhone());
    }

    /** Nomor WhatsApp kosong berarti nomor dihapus; selain itu divalidasi dan dinormalisasi. */
    public User updateProfile(int userId, String fullName, String newPassword, String phone)
            throws EntityNotFoundException, ValidationException {
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong.");
        }
        String normalizedPhone = PhoneNumber.normalize(phone);
        User user = getUser(userId);
        user.changeFullName(fullName.trim());
        user.changePhone(normalizedPhone);
        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 8) {
                throw new ValidationException("Kata sandi baru minimal 8 karakter.");
            }
            user.changePasswordHash(PasswordHasher.hash(newPassword));
        }
        return userRepository.save(user);
    }

    public User updatePhoto(int userId, String photoPath)
            throws EntityNotFoundException, ValidationException {
        if (photoPath == null || photoPath.isBlank()) {
            throw new ValidationException("Path foto tidak valid.");
        }
        User user = getUser(userId);
        user.changePhotoPath(photoPath);
        return userRepository.save(user);
    }
}

