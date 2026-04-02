package com.vnova.core.turn.service;

import com.vnova.core.turn.exception.AudioNotReadyException;
import com.vnova.core.turn.exception.TurnNotFoundException;
import com.vnova.core.turn.repository.TurnRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.io.File;
import java.util.UUID;

/**
 * Service for securely locating and streaming generated speech response resources.
 */
@Service
public class VoiceOutputService {

    private static final Logger log = LoggerFactory.getLogger(VoiceOutputService.class);
    private final TurnRepository turnRepository;

    public VoiceOutputService(TurnRepository turnRepository) {
        this.turnRepository = turnRepository;
    }

    /**
     * Attempts to resolve the synthesized TTS audio string into a readable Resource segment.
     */
    public Mono<Resource> fetchAudioResponse(UUID turnId) {
        return turnRepository.findById(turnId)
                .switchIfEmpty(Mono.error(new TurnNotFoundException("Requested turn does not exist")))
                .flatMap(turn -> {
                    String audioPath = turn.getResponseAudioPath();
                    
                    if (audioPath == null || audioPath.isBlank()) {
                        return Mono.error(new AudioNotReadyException("Audio response not ready yet"));
                    }

                    File audioFile = new File(audioPath);
                    if (!audioFile.exists() || !audioFile.isFile()) {
                        return Mono.error(new AudioNotReadyException("Audio response not ready yet"));
                    }

                    String filename = audioFile.getName();
                    String extension = filename.lastIndexOf(".") > 0 ? filename.substring(filename.lastIndexOf(".") + 1) : "unknown";
                    double sizeMb = audioFile.length() / (1024.0 * 1024.0);

                    log.info("Voice output served | turnId={} | format={} | size={}MB", 
                            turnId, extension, String.format("%.1f", sizeMb));

                    return Mono.just(new FileSystemResource(audioFile));
                });
    }
}
