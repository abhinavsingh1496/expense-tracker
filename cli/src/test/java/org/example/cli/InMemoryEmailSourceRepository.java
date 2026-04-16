package org.example.cli;

import org.example.core.domain.EmailSource;
import org.example.core.repository.EmailSourceRepository;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

class InMemoryEmailSourceRepository implements EmailSourceRepository {

    private final List<EmailSource> sources = new ArrayList<>();

    void add(EmailSource... s) {
        sources.addAll(Arrays.asList(s));
    }

    @Override
    public List<EmailSource> findAll() {
        return new ArrayList<>(sources);
    }

    @Override
    public void save(EmailSource source) {
        sources.add(source);
    }

    @Override
    public Optional<EmailSource> findByEmail(String emailAddress) {
        return sources.stream()
                .filter(s -> s.getEmailAddress().equalsIgnoreCase(emailAddress))
                .findFirst();
    }
}
