package com.backend.kvitt.receipt;

import com.backend.kvitt.user.User;
import com.backend.kvitt.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class ReceiptService {

    private final ReceiptRepository receiptRepository;
    private final UserRepository userRepository;

    public ReceiptService(ReceiptRepository receiptRepository, UserRepository userRepository) {
        this.receiptRepository = receiptRepository;
        this.userRepository = userRepository;
    }

    public List<Receipt> getAllReceipts() {
        return receiptRepository.findAll();
    }

    public Receipt getReceipt(Long id) {
        return receiptRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Receipt not found"));
    }

    public Receipt saveReceipt(Receipt receipt) {
        if (receipt.getUser() == null || receipt.getUser().getId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Receipt must be linked to a valid user ID.");
        }

        User existingUser = userRepository.findById(receipt.getUser().getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User entity reference not found."));

        receipt.setUser(existingUser);

        return receiptRepository.save(receipt);
    }
}
