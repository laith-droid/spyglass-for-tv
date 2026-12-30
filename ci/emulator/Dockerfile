# Android SDK plus the libraries the emulator needs.
FROM ghcr.io/cirruslabs/android-sdk:34
RUN apt-get update -qq && apt-get install -y -qq --no-install-recommends libpulse0 libnss3 libx11-6 libxcb1 libxkbfile1 \
    libxcomposite1 libxcursor1 libxi6 libxtst6 libxdamage1 libgl1 libglu1-mesa libasound2* libdbus-1-3 libsm6 libice6 \
    libxrender1 libxext6 libxcb-cursor0 >/dev/null && rm -rf /var/lib/apt/lists/*
