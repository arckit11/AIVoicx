/**
 * ElevenLabs Service
 * 
 * Provides Speech-to-Text (STT) via Scribe v2 and Text-to-Speech (TTS)
 * directly from the frontend using the ElevenLabs REST API.
 */

const API_KEY = import.meta.env.VITE_ELEVENLABS_API_KEY as string;
const VOICE_ID = import.meta.env.VITE_ELEVENLABS_VOICE_ID as string || 'JBFqnCBsd6RMkjVDRZzb';

const BASE_URL = 'https://api.elevenlabs.io/v1';

export interface SttResponse {
  language_code: string;
  language_probability: number;
  text: string;
  words?: Array<{
    text: string;
    start: number;
    end: number;
    type: string;
    speaker_id?: string;
  }>;
}

/**
 * Record audio from the microphone.
 * Returns a Blob of the recorded audio and a stop function.
 */
export function createMicRecorder(): {
  start: () => Promise<{ stop: () => Promise<Blob>; cancel: () => void }>;
} {
  return {
    start: async () => {
      const stream = await navigator.mediaDevices.getUserMedia({
        audio: {
          channelCount: 1,
          sampleRate: 16000,
          echoCancellation: true,
          noiseSuppression: true,
        },
      });

      const mediaRecorder = new MediaRecorder(stream, {
        mimeType: MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
          ? 'audio/webm;codecs=opus'
          : 'audio/webm',
      });

      const chunks: Blob[] = [];

      mediaRecorder.ondataavailable = (e) => {
        if (e.data.size > 0) chunks.push(e.data);
      };

      mediaRecorder.start(100); // Collect data every 100ms

      return {
        stop: () =>
          new Promise<Blob>((resolve) => {
            mediaRecorder.onstop = () => {
              stream.getTracks().forEach((t) => t.stop());
              const blob = new Blob(chunks, { type: mediaRecorder.mimeType });
              resolve(blob);
            };
            mediaRecorder.stop();
          }),
        cancel: () => {
          mediaRecorder.stop();
          stream.getTracks().forEach((t) => t.stop());
        },
      };
    },
  };
}

/**
 * Transcribe an audio blob using ElevenLabs Scribe v2 (STT).
 * POST https://api.elevenlabs.io/v1/speech-to-text
 */
export async function transcribeAudio(audioBlob: Blob): Promise<SttResponse> {
  const formData = new FormData();
  formData.append('file', audioBlob, 'recording.webm');
  formData.append('model_id', 'scribe_v2');
  formData.append('language_code', 'en');

  const response = await fetch(`${BASE_URL}/speech-to-text`, {
    method: 'POST',
    headers: {
      'xi-api-key': API_KEY,
    },
    body: formData,
  });

  if (!response.ok) {
    const errorText = await response.text();
    throw new Error(`ElevenLabs STT failed (${response.status}): ${errorText}`);
  }

  return response.json();
}

/**
 * Convert text to speech using ElevenLabs TTS.
 * Returns an AudioBuffer-ready Blob (mp3).
 * POST https://api.elevenlabs.io/v1/text-to-speech/{voice_id}
 */
export async function textToSpeech(
  text: string,
  voiceId: string = VOICE_ID
): Promise<Blob> {
  const response = await fetch(
    `${BASE_URL}/text-to-speech/${voiceId}?output_format=mp3_44100_128`,
    {
      method: 'POST',
      headers: {
        'xi-api-key': API_KEY,
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({
        text,
        model_id: 'eleven_multilingual_v2',
        voice_settings: {
          stability: 0.5,
          similarity_boost: 0.75,
          style: 0.0,
          use_speaker_boost: true,
        },
      }),
    }
  );

  if (!response.ok) {
    const errorText = await response.text();
    throw new Error(`ElevenLabs TTS failed (${response.status}): ${errorText}`);
  }

  return response.blob();
}

/**
 * Play an audio blob through the browser speakers.
 * Returns a promise that resolves when playback completes.
 */
export function playAudioBlob(blob: Blob): { promise: Promise<void>; stop: () => void } {
  const url = URL.createObjectURL(blob);
  const audio = new Audio(url);

  const promise = new Promise<void>((resolve, reject) => {
    audio.onended = () => {
      URL.revokeObjectURL(url);
      resolve();
    };
    audio.onerror = (e) => {
      URL.revokeObjectURL(url);
      reject(e);
    };
    audio.play().catch(reject);
  });

  return {
    promise,
    stop: () => {
      audio.pause();
      audio.currentTime = 0;
      URL.revokeObjectURL(url);
    },
  };
}
