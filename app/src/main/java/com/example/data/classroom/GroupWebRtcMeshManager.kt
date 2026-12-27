package com.example.data.classroom

import android.content.Context
import android.media.AudioManager
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraEnumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.MediaStreamTrack
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.RtpTransceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.audio.JavaAudioDeviceModule
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

class GroupWebRtcMeshManager(
    context: Context,
    private val onSendSignal: (toUid: String, toSessionId: String, type: String, payloadJson: String) -> Unit
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL

    val eglBase: EglBase = EglBase.create()
    val eglContext: EglBase.Context get() = eglBase.eglBaseContext

    private var factory: PeerConnectionFactory? = null
    private var audioDeviceModule: JavaAudioDeviceModule? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null
    private var cameraEnumerator: CameraEnumerator? = null
    private var currentCameraName: String? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var videoSource: VideoSource? = null
    private var audioSource: AudioSource? = null

    private var localAudioTrack: AudioTrack? = null
    private var localVideoTrackInternal: VideoTrack? = null

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTracks = MutableStateFlow<Map<String, VideoTrack>>(emptyMap())
    val remoteVideoTracks: StateFlow<Map<String, VideoTrack>> = _remoteVideoTracks.asStateFlow()

    private val _isFrontCamera = MutableStateFlow(true)
    val isFrontCamera: StateFlow<Boolean> = _isFrontCamera.asStateFlow()

    private val peerConnections = ConcurrentHashMap<String, PeerConnection>()
    private val peerSessionIds = ConcurrentHashMap<String, String>()
    private val remoteAudioTracks = ConcurrentHashMap<String, AudioTrack>()
    private val pendingIceCandidates = ConcurrentHashMap<String, MutableList<IceCandidate>>()
    private val hasRemoteDescription = ConcurrentHashMap<String, Boolean>()
    private val makingOffer = ConcurrentHashMap<String, Boolean>()
    private val peerCreatedAtMs = ConcurrentHashMap<String, Long>()
    private val iceRestartAttempts = ConcurrentHashMap<String, AtomicInteger>()

    @Volatile
    private var currentLocalUid: String = ""
    @Volatile
    private var isStarted = false
    @Volatile
    private var isMicOn = true
    @Volatile
    private var isCameraOn = true
    @Volatile
    private var isDeafened = false

    fun startLocalMedia(micEnabled: Boolean, cameraEnabled: Boolean, deafened: Boolean) {
        if (isStarted) {
            setMicEnabled(micEnabled)
            setCameraEnabled(cameraEnabled)
            setDeafened(deafened)
            return
        }
        isStarted = true
        isMicOn = micEnabled
        isCameraOn = cameraEnabled
        isDeafened = deafened

        try {
            previousAudioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = true
        } catch (_: Exception) {
        }

        try {
            val initOptions = PeerConnectionFactory.InitializationOptions.builder(appContext)
                .setEnableInternalTracer(false)
                .createInitializationOptions()
            PeerConnectionFactory.initialize(initOptions)

            val adm = JavaAudioDeviceModule.builder(appContext).createAudioDeviceModule()
            audioDeviceModule = adm

            val encoderFactory = DefaultVideoEncoderFactory(eglBase.eglBaseContext, true, true)
            val decoderFactory = DefaultVideoDecoderFactory(eglBase.eglBaseContext)

            val pcf = PeerConnectionFactory.builder()
                .setAudioDeviceModule(adm)
                .setVideoEncoderFactory(encoderFactory)
                .setVideoDecoderFactory(decoderFactory)
                .createPeerConnectionFactory()
            factory = pcf

            val aSource = pcf.createAudioSource(MediaConstraints())
            audioSource = aSource
            val aTrack = pcf.createAudioTrack("ARDAMSa0", aSource)
            aTrack.setEnabled(micEnabled && !deafened)
            localAudioTrack = aTrack

            startCameraCapture(pcf, cameraEnabled, preferFront = true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize local media", e)
        }
    }

    private fun createCameraEventsHandler() = object : CameraVideoCapturer.CameraEventsHandler {
        override fun onCameraError(errorDescription: String?) {
            Log.w(TAG, "Camera error: $errorDescription")
        }

        override fun onCameraDisconnected() {
            Log.w(TAG, "Camera disconnected")
        }

        override fun onCameraFreezed(errorDescription: String?) {
            Log.w(TAG, "Camera frozen: $errorDescription")
        }

        override fun onCameraOpening(cameraName: String?) {}
        override fun onFirstFrameAvailable() {}
        override fun onCameraClosed() {}
    }

    private fun createEnumerator(): CameraEnumerator {
        return cameraEnumerator ?: (if (Camera2Enumerator.isSupported(appContext)) {
            Camera2Enumerator(appContext)
        } else {
            Camera1Enumerator(true)
        }).also { cameraEnumerator = it }
    }

    private fun startCameraCapture(
        pcf: PeerConnectionFactory,
        cameraEnabled: Boolean,
        preferFront: Boolean
    ) {
        try {
            val enumerator = createEnumerator()
            val names = enumerator.deviceNames
            if (names.isEmpty()) return
            val chosenName = if (preferFront) {
                names.firstOrNull { enumerator.isFrontFacing(it) } ?: names.first()
            } else {
                names.firstOrNull { enumerator.isBackFacing(it) } ?: names.first()
            }
            currentCameraName = chosenName
            _isFrontCamera.value = enumerator.isFrontFacing(chosenName)

            val capturer = enumerator.createCapturer(chosenName, createCameraEventsHandler()) ?: return
            videoCapturer = capturer

            val texHelper = surfaceTextureHelper
                ?: SurfaceTextureHelper.create("WebRtcCaptureThread", eglBase.eglBaseContext)
                    .also { surfaceTextureHelper = it }

            val vSource = videoSource
                ?: pcf.createVideoSource(capturer.isScreencast)
                    .also { videoSource = it }

            capturer.initialize(texHelper, appContext, vSource.capturerObserver)
            if (cameraEnabled) {
                capturer.startCapture(CAPTURE_WIDTH, CAPTURE_HEIGHT, CAPTURE_FPS)
            }

            val vTrack = localVideoTrackInternal ?: pcf.createVideoTrack("ARDAMSv0", vSource).also {
                localVideoTrackInternal = it
            }
            vTrack.setEnabled(cameraEnabled)
            _localVideoTrack.value = vTrack

            // Attach track to any peer connections created before camera was ready
            val streamIds = listOf(STREAM_ID)
            peerConnections.values.forEach { pc ->
                try {
                    val hasVideoSender = pc.senders.any { it.track()?.kind() == "video" }
                    if (!hasVideoSender) {
                        pc.addTrack(vTrack, streamIds)
                    }
                } catch (_: Exception) {
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Camera init failed (continuing audio-only): ${e.message}")
        }
    }

    fun setMicEnabled(enabled: Boolean) {
        isMicOn = enabled
        try {
            localAudioTrack?.setEnabled(enabled && !isDeafened)
        } catch (_: Exception) {
        }
    }

    fun setCameraEnabled(enabled: Boolean) {
        isCameraOn = enabled
        try {
            localVideoTrackInternal?.setEnabled(enabled)
            val capturer = videoCapturer
            if (enabled) {
                if (capturer != null) {
                    capturer.startCapture(CAPTURE_WIDTH, CAPTURE_HEIGHT, CAPTURE_FPS)
                } else {
                    factory?.let { startCameraCapture(it, cameraEnabled = true, preferFront = _isFrontCamera.value) }
                }
            } else {
                capturer?.stopCapture()
            }
        } catch (e: Exception) {
            Log.w(TAG, "setCameraEnabled($enabled) failed: ${e.message}")
        }
    }

    fun setDeafened(deafened: Boolean) {
        isDeafened = deafened
        try {
            localAudioTrack?.setEnabled(isMicOn && !deafened)
        } catch (_: Exception) {
        }
        remoteAudioTracks.values.forEach { track ->
            try {
                track.setEnabled(!deafened)
            } catch (_: Exception) {
            }
        }
    }

    fun switchCamera() {
        val enumerator = createEnumerator()
        val names = enumerator.deviceNames
        if (names.isEmpty()) return

        val wantFront = !_isFrontCamera.value
        val targetName = if (wantFront) {
            names.firstOrNull { enumerator.isFrontFacing(it) }
        } else {
            names.firstOrNull { enumerator.isBackFacing(it) }
        } ?: names.firstOrNull { it != currentCameraName } ?: return

        val capturer = videoCapturer
        if (capturer == null) {
            factory?.let { startCameraCapture(it, cameraEnabled = isCameraOn, preferFront = wantFront) }
            return
        }

        if (!isCameraOn) {
            setCameraEnabled(true)
        }

        try {
            capturer.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFront: Boolean) {
                    currentCameraName = targetName
                    _isFrontCamera.value = isFront
                }

                override fun onCameraSwitchError(errorDescription: String?) {
                    Log.w(TAG, "switchCamera failed ($errorDescription), recreating capturer for $targetName")
                    recreateCapturerForCamera(targetName, wantFront)
                }
            }, targetName)
        } catch (e: Exception) {
            Log.w(TAG, "switchCamera threw ${e.message}, recreating capturer")
            recreateCapturerForCamera(targetName, wantFront)
        }
    }

    private fun recreateCapturerForCamera(targetName: String, isFront: Boolean) {
        val texHelper = surfaceTextureHelper ?: return
        val vSource = videoSource ?: return
        val enumerator = createEnumerator()
        try {
            videoCapturer?.stopCapture()
        } catch (_: Exception) {
        }
        try {
            videoCapturer?.dispose()
        } catch (_: Exception) {
        }
        videoCapturer = null

        try {
            val nextCapturer = enumerator.createCapturer(targetName, createCameraEventsHandler()) ?: return
            videoCapturer = nextCapturer
            nextCapturer.initialize(texHelper, appContext, vSource.capturerObserver)
            if (isCameraOn) {
                nextCapturer.startCapture(CAPTURE_WIDTH, CAPTURE_HEIGHT, CAPTURE_FPS)
            }
            currentCameraName = targetName
            _isFrontCamera.value = isFront
        } catch (e: Exception) {
            Log.w(TAG, "recreateCapturerForCamera failed: ${e.message}")
        }
    }

    fun syncPeers(localUid: String, remoteSessions: Map<String, String>) {
        if (!isStarted || factory == null || localUid.isBlank()) return
        currentLocalUid = localUid

        // Close peers that left
        for (peerUid in peerConnections.keys.toList()) {
            if (peerUid !in remoteSessions.keys) {
                closePeer(peerUid)
            }
        }

        // Open connections or restart if remote peer's sessionId changed
        for ((peerUid, remoteSessionId) in remoteSessions) {
            if (peerUid == localUid) continue
            val prevSession = peerSessionIds[peerUid]
            if (prevSession != null && remoteSessionId.isNotBlank() && prevSession != remoteSessionId) {
                closePeer(peerUid)
            }
            if (remoteSessionId.isNotBlank()) {
                peerSessionIds[peerUid] = remoteSessionId
            }

            val existing = peerConnections[peerUid]
            if (existing == null) {
                val pc = getOrCreatePeerConnection(peerUid) ?: continue
                if (localUid < peerUid) {
                    createAndSendOffer(peerUid, pc, iceRestart = false)
                }
            } else {
                // Watchdog: if initial offer went unanswered for >6s (e.g. peer's SSE started late), re-send once
                val createdAt = peerCreatedAtMs[peerUid] ?: 0L
                val now = System.currentTimeMillis()
                if (
                    localUid < peerUid &&
                    hasRemoteDescription[peerUid] != true &&
                    makingOffer[peerUid] != true &&
                    existing.signalingState() == PeerConnection.SignalingState.HAVE_LOCAL_OFFER &&
                    now - createdAt > 6_000L
                ) {
                    peerCreatedAtMs[peerUid] = now
                    val localDesc = existing.localDescription
                    if (localDesc != null) {
                        val json = JSONObject().apply {
                            put("type", localDesc.type.canonicalForm())
                            put("sdp", localDesc.description)
                        }.toString()
                        onSendSignal(peerUid, peerSessionIds[peerUid].orEmpty(), "offer", json)
                    }
                }
            }
        }
    }

    private fun getOrCreatePeerConnection(remoteUid: String): PeerConnection? {
        peerConnections[remoteUid]?.let { return it }
        val pcf = factory ?: return null

        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun1.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun2.l.google.com:19302").createIceServer(),
            PeerConnection.IceServer.builder("stun:stun.cloudflare.com:3478").createIceServer()
        )
        val rtcConfig = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
            continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
            tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
            bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
            rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
            enableImplicitRollback = true
        }

        val observer = object : PeerConnection.Observer {
            override fun onSignalingChange(newState: PeerConnection.SignalingState?) {}

            override fun onIceConnectionChange(newState: PeerConnection.IceConnectionState?) {
                if (newState == PeerConnection.IceConnectionState.FAILED) {
                    val attempts = iceRestartAttempts.getOrPut(remoteUid) { AtomicInteger(0) }
                    if (currentLocalUid.isNotBlank() && currentLocalUid < remoteUid && attempts.incrementAndGet() <= 2) {
                        peerConnections[remoteUid]?.let { pc ->
                            createAndSendOffer(remoteUid, pc, iceRestart = true)
                        }
                    }
                } else if (newState == PeerConnection.IceConnectionState.CONNECTED ||
                    newState == PeerConnection.IceConnectionState.COMPLETED
                ) {
                    iceRestartAttempts[remoteUid]?.set(0)
                }
            }

            override fun onIceConnectionReceivingChange(receiving: Boolean) {}

            override fun onIceGatheringChange(newState: PeerConnection.IceGatheringState?) {}

            override fun onIceCandidate(candidate: IceCandidate?) {
                if (candidate == null) return
                val json = JSONObject().apply {
                    put("sdpMid", candidate.sdpMid ?: "")
                    put("sdpMLineIndex", candidate.sdpMLineIndex)
                    put("sdp", candidate.sdp)
                }.toString()
                onSendSignal(remoteUid, peerSessionIds[remoteUid].orEmpty(), "ice", json)
            }

            override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}

            override fun onAddStream(stream: MediaStream?) {
                stream?.videoTracks?.firstOrNull()?.let { attachRemoteVideoTrack(remoteUid, it) }
                stream?.audioTracks?.firstOrNull()?.let { attachRemoteAudioTrack(remoteUid, it) }
            }

            override fun onRemoveStream(stream: MediaStream?) {
                _remoteVideoTracks.value = _remoteVideoTracks.value - remoteUid
                remoteAudioTracks.remove(remoteUid)
            }

            override fun onDataChannel(dataChannel: DataChannel?) {}

            override fun onRenegotiationNeeded() {}

            override fun onTrack(transceiver: RtpTransceiver?) {
                handleRemoteTrack(remoteUid, transceiver?.receiver?.track())
            }

            override fun onAddTrack(receiver: RtpReceiver?, mediaStreams: Array<out MediaStream>?) {
                handleRemoteTrack(remoteUid, receiver?.track())
            }

            override fun onRemoveTrack(receiver: RtpReceiver?) {
                val track = receiver?.track()
                if (track is VideoTrack) {
                    val current = _remoteVideoTracks.value[remoteUid]
                    if (current?.id() == track.id()) {
                        _remoteVideoTracks.value = _remoteVideoTracks.value - remoteUid
                    }
                }
            }
        }

        val pc = pcf.createPeerConnection(rtcConfig, observer) ?: return null
        val streamIds = listOf(STREAM_ID)
        localAudioTrack?.let { pc.addTrack(it, streamIds) }
        localVideoTrackInternal?.let { pc.addTrack(it, streamIds) }

        peerConnections[remoteUid] = pc
        hasRemoteDescription[remoteUid] = false
        makingOffer[remoteUid] = false
        peerCreatedAtMs[remoteUid] = System.currentTimeMillis()
        return pc
    }

    private fun handleRemoteTrack(remoteUid: String, track: MediaStreamTrack?) {
        when (track) {
            is VideoTrack -> attachRemoteVideoTrack(remoteUid, track)
            is AudioTrack -> attachRemoteAudioTrack(remoteUid, track)
        }
    }

    private fun attachRemoteVideoTrack(remoteUid: String, track: VideoTrack) {
        try {
            track.setEnabled(true)
        } catch (_: Exception) {
        }
        val existing = _remoteVideoTracks.value[remoteUid]
        if (existing != null && existing.id() == track.id() && existing.state() == MediaStreamTrack.State.LIVE) {
            return
        }
        _remoteVideoTracks.value = _remoteVideoTracks.value + (remoteUid to track)
    }

    private fun attachRemoteAudioTrack(remoteUid: String, track: AudioTrack) {
        try {
            track.setEnabled(!isDeafened)
        } catch (_: Exception) {
        }
        remoteAudioTracks[remoteUid] = track
    }

    private fun createAndSendOffer(remoteUid: String, pc: PeerConnection, iceRestart: Boolean) {
        makingOffer[remoteUid] = true
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
        pc.createOffer(object : SdpObserverAdapter() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) {
                    makingOffer[remoteUid] = false
                    return
                }
                pc.setLocalDescription(object : SdpObserverAdapter() {
                    override fun onSetSuccess() {
                        makingOffer[remoteUid] = false
                        val json = JSONObject().apply {
                            put("type", sdp.type.canonicalForm())
                            put("sdp", sdp.description)
                        }.toString()
                        onSendSignal(remoteUid, peerSessionIds[remoteUid].orEmpty(), "offer", json)
                    }

                    override fun onSetFailure(error: String?) {
                        makingOffer[remoteUid] = false
                        super.onSetFailure(error)
                    }
                }, sdp)
            }

            override fun onCreateFailure(error: String?) {
                makingOffer[remoteUid] = false
                super.onCreateFailure(error)
            }
        }, constraints)
    }

    fun handleIncomingSignal(
        localUid: String,
        fromUid: String,
        fromSessionId: String,
        type: String,
        payloadJson: String
    ) {
        if (!isStarted || fromUid.isBlank() || fromUid == localUid) return
        currentLocalUid = localUid

        if (fromSessionId.isNotBlank()) {
            val prevSession = peerSessionIds[fromUid]
            if (prevSession != null && prevSession != fromSessionId) {
                closePeer(fromUid)
            }
            peerSessionIds[fromUid] = fromSessionId
        }

        val pc = getOrCreatePeerConnection(fromUid) ?: return
        try {
            val json = JSONObject(payloadJson)
            when (type) {
                "offer" -> {
                    val sdpStr = json.optString("sdp", "")
                    if (sdpStr.isBlank()) return
                    val isPolite = localUid.isBlank() || localUid > fromUid
                    val offerCollision = (makingOffer[fromUid] == true) ||
                        (pc.signalingState() != PeerConnection.SignalingState.STABLE)
                    if (offerCollision && !isPolite) {
                        return
                    }

                    val offer = SessionDescription(SessionDescription.Type.OFFER, sdpStr)
                    pc.setRemoteDescription(object : SdpObserverAdapter() {
                        override fun onSetSuccess() {
                            hasRemoteDescription[fromUid] = true
                            flushIceCandidates(fromUid, pc)
                            val constraints = MediaConstraints().apply {
                                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                                mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
                            }
                            pc.createAnswer(object : SdpObserverAdapter() {
                                override fun onCreateSuccess(sdp: SessionDescription?) {
                                    if (sdp == null) return
                                    pc.setLocalDescription(object : SdpObserverAdapter() {
                                        override fun onSetSuccess() {
                                            val outJson = JSONObject().apply {
                                                put("type", sdp.type.canonicalForm())
                                                put("sdp", sdp.description)
                                            }.toString()
                                            onSendSignal(fromUid, peerSessionIds[fromUid].orEmpty(), "answer", outJson)
                                        }
                                    }, sdp)
                                }
                            }, constraints)
                        }
                    }, offer)
                }

                "answer" -> {
                    val sdpStr = json.optString("sdp", "")
                    if (sdpStr.isBlank()) return
                    if (pc.signalingState() == PeerConnection.SignalingState.STABLE) return
                    val answer = SessionDescription(SessionDescription.Type.ANSWER, sdpStr)
                    pc.setRemoteDescription(object : SdpObserverAdapter() {
                        override fun onSetSuccess() {
                            hasRemoteDescription[fromUid] = true
                            flushIceCandidates(fromUid, pc)
                        }
                    }, answer)
                }

                "ice" -> {
                    val candidateStr = json.optString("sdp", "")
                    if (candidateStr.isBlank()) return
                    val candidate = IceCandidate(
                        json.optString("sdpMid", ""),
                        json.optInt("sdpMLineIndex", 0),
                        candidateStr
                    )
                    if (hasRemoteDescription[fromUid] == true) {
                        pc.addIceCandidate(candidate)
                    } else {
                        pendingIceCandidates.getOrPut(fromUid) { mutableListOf() }.add(candidate)
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Signal handling error from $fromUid: ${e.message}")
        }
    }

    private fun flushIceCandidates(remoteUid: String, pc: PeerConnection) {
        val list = pendingIceCandidates.remove(remoteUid) ?: return
        for (c in list) {
            try {
                pc.addIceCandidate(c)
            } catch (_: Exception) {
            }
        }
    }

    private fun closePeer(remoteUid: String) {
        peerConnections.remove(remoteUid)?.let {
            try {
                it.close()
                it.dispose()
            } catch (_: Exception) {
            }
        }
        peerSessionIds.remove(remoteUid)
        remoteAudioTracks.remove(remoteUid)
        pendingIceCandidates.remove(remoteUid)
        hasRemoteDescription.remove(remoteUid)
        makingOffer.remove(remoteUid)
        peerCreatedAtMs.remove(remoteUid)
        iceRestartAttempts.remove(remoteUid)
        _remoteVideoTracks.value = _remoteVideoTracks.value - remoteUid
    }

    fun releaseAll() {
        isStarted = false
        for (uid in peerConnections.keys.toList()) {
            closePeer(uid)
        }
        _remoteVideoTracks.value = emptyMap()
        _localVideoTrack.value = null
        currentCameraName = null

        try {
            videoCapturer?.stopCapture()
            videoCapturer?.dispose()
        } catch (_: Exception) {
        }
        videoCapturer = null

        try {
            localVideoTrackInternal?.dispose()
            localAudioTrack?.dispose()
            videoSource?.dispose()
            audioSource?.dispose()
            surfaceTextureHelper?.dispose()
            audioDeviceModule?.release()
            factory?.dispose()
        } catch (_: Exception) {
        }
        localVideoTrackInternal = null
        localAudioTrack = null
        videoSource = null
        audioSource = null
        surfaceTextureHelper = null
        audioDeviceModule = null
        factory = null

        try {
            audioManager?.mode = previousAudioMode
            @Suppress("DEPRECATION")
            audioManager?.isSpeakerphoneOn = false
        } catch (_: Exception) {
        }
    }

    fun destroyCompletely() {
        releaseAll()
        try {
            eglBase.release()
        } catch (_: Exception) {
        }
    }

    private open class SdpObserverAdapter : SdpObserver {
        override fun onCreateSuccess(sdp: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String?) {
            Log.w(TAG, "SDP create error: $error")
        }

        override fun onSetFailure(error: String?) {
            Log.w(TAG, "SDP set error: $error")
        }
    }

    companion object {
        private const val TAG = "WebRtcMesh"
        private const val STREAM_ID = "tablics_call_stream"
        private const val CAPTURE_WIDTH = 640
        private const val CAPTURE_HEIGHT = 480
        private const val CAPTURE_FPS = 24
    }
}
