/** The complete English copy contract for the public website. */
export const en = {
  locale: 'en',
  language: 'English',
  meta: {
    homeTitle: 'Ocho - Interval workout timer for Android',
    homeDescription:
      'Interval workout timer for Android: HIIT, EMOM, Tabata, AMRAP and custom circuits. Open source and offline, with no account, no ads and no tracking.',
    privacyTitle: 'Ocho - privacy policy',
    privacyDescription:
      'Read the Ocho privacy policy. Ocho has no account system, analytics, advertising, or Ocho cloud service.',
  },
  navigation: {
    skipToContent: 'Skip to main content',
    homeLabel: 'Ocho home page',
    download: 'Get the app',
  },
  footer: {
    source: 'Source code',
    privacy: 'Privacy',
    support: 'Support',
  },
  downloads: {
    play: 'Google Play',
    playAria: 'Get Ocho on Google Play',
    github: 'APK from GitHub',
    githubAria: 'Download the latest Ocho APK from GitHub',
  },
  home: {
    hero: 'The interval timer you can read from across the gym.',
    work: {
      title: 'Red means work.',
      alt: 'The Ocho workout screen: a full red screen with a large clock, the progress and the next interval.',
    },
    setup: {
      title: 'Set it with one thumb.',
      alt: 'The Ocho setup screen: work and rest as two large numbers with plus and minus buttons.',
    },
    rounds: {
      title: 'Count rounds without looking.',
      alt: 'The Ocho AMRAP screen: a large clock, the round count and a large Round button.',
    },
    modes: {
      title: 'Four ways to suffer.',
      names: { emom: 'EMOM', tabata: 'Tabata', amrap: 'AMRAP', custom: 'Custom' },
    },
    done: {
      clock: 'Done',
      title: ['No account.', 'No ads.', 'No tracking.'],
    },
  },
  privacy: {
    title: 'Privacy policy',
    lede: 'Ocho stores workout data on your device. Ocho does not require an account and does not operate a cloud service for workout data.',
    lastUpdated: 'Last updated: 2026-08-29',
    back: 'Back to Ocho',
    summaryLabel: 'Summary',
    summaryLead: 'Ocho does not operate a server or account system. The Ocho source code does not include personal-data collection, analytics, crash reporting, advertising, cloud workout synchronisation, or an Ocho upload service.',
    summaryPoints: [
      { title: 'Local data', detail: 'Ocho does not upload workout settings' },
      { title: 'No tracking', detail: 'Ocho has no analytics or advertising' },
      { title: 'Open source', detail: 'The source code and privacy policy are public' },
    ],
    sections: [
      {
        title: 'Local data',
        paragraphs: [
          'Ocho stores workout settings and saved presets in Android DataStore preferences on your device.',
          'Ocho does not upload this data.',
          'Android or the device manufacturer can back up, transfer, or restore eligible data. These functions depend on the device configuration. Ocho does not operate these services and does not control their data retention.',
        ],
      },
      {
        title: 'Permissions and network access',
        paragraphs: [
          'Both app versions use vibration, foreground-service, wake-lock, and notification permissions. These permissions support reliable interval timing.',
          'The Google Play version has no network permission and no package-install permission. It does not contain an Ocho update function. Google Play manages updates for this version.',
          'The GitHub version checks the public GitHub Releases API. It uses Android DownloadManager to download the official release APK. Ocho checks the release URL and package identity before it gives the APK to Android.',
          'The GitHub version requests REQUEST_INSTALL_PACKAGES so that you can start the APK installation. Android requires you to permit installation from an unknown source. Ocho does not install updates without your action.',
        ],
      },
      {
        title: 'Licences',
        paragraphs: [
          'The Ocho source code uses the GPLv3 licence. Third-party fonts, icons, and libraries use their own licences. Read the GPLv3 licence and the third-party notices for details.',
        ],
      },
      {
        title: 'Contact',
        paragraphs: ['For support, send an email to support@danielkindl.dev or create an issue in the Ocho issue tracker.'],
      },
    ],
    licenseLead: 'The Ocho source code uses the GPLv3 licence. Third-party fonts, icons, and libraries use their own licences. Read the',
    licenseJoin: 'and the',
    contactLead: 'For support, send an email to',
    contactJoin: 'or create an issue in the',
    email: 'support@danielkindl.dev',
    gplLicense: 'GPLv3 licence',
    thirdPartyNotices: 'third-party notices',
    issueTracker: 'Ocho issue tracker',
    source: 'View the privacy policy source in the repository',
  },
} as const;

export type SiteCopy = typeof en;
