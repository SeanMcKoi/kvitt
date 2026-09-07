package com.backend.kvitt.user;

import com.backend.kvitt.receipt.Receipt;
import com.backend.kvitt.receipt.ReceiptRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ReceiptRepository receiptRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            ReceiptRepository receiptRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.receiptRepository = receiptRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(user -> new UserResponse(
                        user.getId(),
                        user.getEmail()
                ))
                .toList();
    }

    public UserResponse createUser(User user) {

        String hashedPassword = passwordEncoder.encode(user.getPassword());

        User userToSave = new User(
                user.getEmail(),
                hashedPassword
        );

        User savedUser = userRepository.save(userToSave);

        return new UserResponse(
                savedUser.getId(),
                savedUser.getEmail()
        );
    }

    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found with id: " + id
                        )
                );

        return new UserResponse(
                user.getId(),
                user.getEmail()
        );
    }

    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found with email: " + email
                        )
                );

        return new UserResponse(
                user.getId(),
                user.getEmail()
        );
    }

    public List<Receipt> getUserReceipts(Long id) {
        if (!userRepository.existsById(id)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "User not found with id: " + id
            );
        }

        return receiptRepository.findByUserId(id);
    }

    public List<Receipt> getUserReceiptsByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found with email: " + email
                        )
                );

        return receiptRepository.findByUserId(user.getId());
    }
}