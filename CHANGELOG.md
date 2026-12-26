# Changelog

## 0.2.0-dev
- Added destination folder selection via Storage Access Framework (OpenDocumentTree)
- Persistable URI permissions with DataStore storage
- Receive path writes to chosen SAF folder via DocumentFile, or falls back to MediaStore.Downloads
- Grant validation on receive; clear destination option
- Updated dependencies (androidx.documentfile)

## 0.1.1
- Sprint 1 preparation: modular structure, Compose UI, basic send/receive over TCP
- ViewModel + StateFlow, Preferences DataStore
- Manifest validation and VerifiedStream primitives
