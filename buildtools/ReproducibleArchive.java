//    uniCenta oPOS  -  Touch Friendly Point Of Sale
//    Copyright (c) 2026-2027 @vendese
//    http://
//
//    This file is part of uniCenta oPOS.
//
//    uniCenta oPOS is free software: you can redistribute it and/or modify
//    it under the terms of the GNU General Public License as published by
//    the Free Software Foundation, either version 3 of the License, or
//    (at your option) any later version.
//
//    uniCenta oPOS is distributed in the hope that it will be useful,
//    but WITHOUT ANY WARRANTY; without even the implied warranty of
//    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
//    GNU General Public License for more details.
//
//    You should have received a copy of the GNU General Public License
//    along with uniCenta oPOS.  If not, see <http://www.gnu.org/licenses/>.

package com.openbravo.buildtools;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/**
 * Normaliza archivos ZIP/JAR para que el build sea reproducible:
 * entradas ordenadas por nombre y fechas fijas (1980-01-01 UTC en cabecera
 * DOS), sin metadatos variables de la plataforma.
 *
 * <p>Uso: {@code java ReproducibleArchive archivo1.zip archivo2.jar ...}</p>
 */
public final class ReproducibleArchive {

    private ReproducibleArchive() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            throw new IllegalArgumentException("Indique al menos un archivo ZIP/JAR");
        }
        for (String arg : args) {
            normalize(new File(arg));
        }
    }

    static void normalize(File archive) throws IOException {
        if (!archive.isFile()) {
            throw new IOException("No existe el archivo: " + archive);
        }
        List<EntryData> entries = new ArrayList<EntryData>();
        ZipFile zip = new ZipFile(archive);
        try {
            Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                ZipEntry entry = enumeration.nextElement();
                EntryData data = new EntryData();
                data.name = entry.getName();
                data.directory = entry.isDirectory();
                data.contents = readAll(zip.getInputStream(entry));
                entries.add(data);
            }
        } finally {
            zip.close();
        }
        Collections.sort(entries);

        File temp = new File(archive.getParentFile(), archive.getName() + ".repro.tmp");
        ZipOutputStream out = new ZipOutputStream(new FileOutputStream(temp));
        try {
            for (EntryData data : entries) {
                ZipEntry entry = new ZipEntry(data.name);
                // setTime(0) hace que java.util.zip use la fecha DOS minima
                // (1980-01-01), independiente de la zona horaria del build.
                entry.setTime(0L);
                if (data.directory) {
                    entry.setMethod(ZipEntry.STORED);
                    entry.setSize(0);
                    entry.setCompressedSize(0);
                    entry.setCrc(0);
                }
                out.putNextEntry(entry);
                if (!data.directory) {
                    out.write(data.contents);
                }
                out.closeEntry();
            }
        } finally {
            out.close();
        }
        if (!archive.delete() || !temp.renameTo(archive)) {
            throw new IOException("No se pudo reemplazar el archivo: " + archive);
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        try {
            java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
            byte[] chunk = new byte[8192];
            int read;
            while ((read = in.read(chunk)) != -1) {
                buffer.write(chunk, 0, read);
            }
            return buffer.toByteArray();
        } finally {
            in.close();
        }
    }

    private static final class EntryData implements Comparable<EntryData> {
        String name;
        boolean directory;
        byte[] contents;

        @Override
        public int compareTo(EntryData other) {
            return name.compareTo(other.name);
        }
    }
}
