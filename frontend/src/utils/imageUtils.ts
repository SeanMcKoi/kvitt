import heic2any from 'heic2any';

export const convertHeicToJpeg = async (file: File): Promise<File> => {
    const isHeic = file.name.toLowerCase().endsWith('.heic') || file.type === 'image/heic';

    if (!isHeic) {
        return file;
    }

    const convertedBlob = await heic2any({
        blob: file,
        toType: 'image/jpeg',
        quality: 0.9,
    });

    const singleBlob = Array.isArray(convertedBlob) ? convertedBlob[0] : convertedBlob;

    return new File(
        [singleBlob],
        file.name.replace(/\.heic$/i, '.jpg'),
        { type: 'image/jpeg' }
    );
};