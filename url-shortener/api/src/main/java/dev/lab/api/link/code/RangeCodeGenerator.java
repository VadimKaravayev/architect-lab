package dev.lab.api.link.code;

import dev.lab.api.link.repositories.LinkRepository;

import java.util.concurrent.locks.ReentrantLock;

import static dev.lab.api.link.utils.Constants.CODE_REQUIRED_LENGTH;

public class RangeCodeGenerator implements CodeGenerator {

    private static final int BLOCK_SIZE = 10_000;

    private final ReentrantLock lock = new ReentrantLock();
    private final LinkRepository repository;
    private long next;
    private long end;

    public RangeCodeGenerator(LinkRepository repository) {
        this.repository = repository;
        this.next = 1;
        this.end = 0;
    }

    @Override
    public String generateCode(String url) {
        lock.lock();
        try {
            if (isBlockUsedUp()) {
                this.next = repository.nextBlockStart();
                this.end = next + BLOCK_SIZE - 1;
            }
            var current = this.next;
            this.next++;
            long shuffled = CodeShuffler.shuffle(current);
            return Base62.encodePadded(shuffled, CODE_REQUIRED_LENGTH);
        } finally {
            lock.unlock();
        }
    }

    private boolean isBlockUsedUp() {
        return next > end;
    }
}
