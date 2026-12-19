package com.keuangan.app;

import com.formdev.flatlaf.FlatLightLaf;
import com.keuangan.app.repository.DatabaseManager;
import com.keuangan.app.repository.TransactionRepository;
import com.keuangan.app.service.TransactionService;
import com.keuangan.app.ui.MainFrame;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        FlatLightLaf.setup();

        SwingUtilities.invokeLater(() -> {
            DatabaseManager dbManager = new DatabaseManager();
            TransactionRepository repository = new TransactionRepository(dbManager);
            TransactionService service = new TransactionService(repository);

            MainFrame frame = new MainFrame(service);
            frame.setVisible(true);
        });
    }
}
