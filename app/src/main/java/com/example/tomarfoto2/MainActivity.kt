package com.example.tomarfoto2

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Bundle
import android.provider.MediaStore
import android.view.ContextMenu
import android.view.MenuItem
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import java.io.FileOutputStream

class MainActivity : AppCompatActivity() {

    private val REQUEST_IMAGE_CAPTURE = 1
    private val REQUEST_RETAKE_PHOTO = 2
    private lateinit var btnTomarFoto: Button
    private lateinit var btnMostrarFotos: Button
    private lateinit var imgFoto: ImageView
    private lateinit var photoListView: ListView
    private lateinit var photoAdapter: ArrayAdapter<String>
    private var photoNamesList = ArrayList<String>()
    private var photoPaths = ArrayList<String>()
    private var selectedPhotoPosition: Int = -1


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        btnTomarFoto = findViewById(R.id.btnTomarFoto)
        btnMostrarFotos = findViewById(R.id.btnMostrarFotos)
        imgFoto = findViewById(R.id.imgFoto)
        photoListView = findViewById(R.id.photoListView)

        // Initialize the adapter and attach it to the ListView
        photoAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, photoNamesList)
        photoListView.adapter = photoAdapter
        // Cargar las fotos de manera inicial
        mostrarFotos()
        // Register the ListView for the context menu
        registerForContextMenu(photoListView)


        btnTomarFoto.setOnClickListener {
            tomarFoto(REQUEST_IMAGE_CAPTURE)
        }

        btnMostrarFotos.setOnClickListener {
            mostrarFotos()
        }

        // Handle ListView item click to display the selected photo
        photoListView.setOnItemClickListener { _, _, position, _ ->
            val photoPath = photoPaths[position]
            val bitmap = BitmapFactory.decodeFile(photoPath)
            imgFoto.setImageBitmap(bitmap)
        }

    }

    private fun tomarFoto(requestCode: Int) {
        Intent(MediaStore.ACTION_IMAGE_CAPTURE).also { takePictureIntent ->
            startActivityForResult(takePictureIntent, requestCode)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK) {
            val imageBitmap = data?.extras?.get("data") as Bitmap
            when (requestCode) {
                REQUEST_IMAGE_CAPTURE -> {
                    imgFoto.setImageBitmap(imageBitmap)
                    savePhoto(imageBitmap)
                }
                REQUEST_RETAKE_PHOTO -> {
                    if (selectedPhotoPosition != -1) {
                        val oldPhotoPath = photoPaths[selectedPhotoPosition]
                        val oldFile = File(oldPhotoPath)
                        val newFile = File(oldFile.parent, "foto_${System.currentTimeMillis()}.jpg")

                        // Replace the old file with the new one
                        saveBitmapToFile(imageBitmap, newFile)
                        oldFile.delete()

                        // Update the lists and adapter
                        photoPaths[selectedPhotoPosition] = newFile.absolutePath
                        photoNamesList[selectedPhotoPosition] = newFile.name
                        photoAdapter.notifyDataSetChanged()
                        imgFoto.setImageBitmap(imageBitmap)
                        Toast.makeText(this, "Foto actualizada", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun savePhoto(imageBitmap: Bitmap) {
        val folder = File(getExternalCacheDir(), "imagenes")
        if (!folder.exists()) {
            folder.mkdirs()
        }
        val file = File(folder, "foto_${System.currentTimeMillis()}.jpg")
        saveBitmapToFile(imageBitmap, file)

        // Add the file to the lists and notify the adapter
        photoPaths.add(file.absolutePath)
        photoNamesList.add(file.name)
        photoAdapter.notifyDataSetChanged()
    }

    private fun saveBitmapToFile(bitmap: Bitmap, file: File) {
        try {
            val out = FileOutputStream(file)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
            out.flush()
            out.close()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun mostrarFotos() {
        val folder = File(getExternalCacheDir(), "imagenes")
        if (folder.exists()) {
            val files = folder.listFiles()
            if (files != null) {
                photoNamesList.clear()
                photoPaths.clear()
                for (file in files) {
                    if (file.isFile) {
                        photoNamesList.add(file.name)
                        photoPaths.add(file.absolutePath)
                    }
                }
                photoAdapter.notifyDataSetChanged()

                if (photoPaths.isNotEmpty()) {
                    val bitmap = BitmapFactory.decodeFile(photoPaths[0])
                    imgFoto.setImageBitmap(bitmap)
                }

            }
        } else {
            Toast.makeText(this, "No hay fotos en la carpeta", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreateContextMenu(
        menu: ContextMenu?,
        v: View?,
        menuInfo: ContextMenu.ContextMenuInfo?
    ) {
        super.onCreateContextMenu(menu, v, menuInfo)
        menuInflater.inflate(R.menu.context_menu, menu)
        val info = menuInfo as AdapterView.AdapterContextMenuInfo
        selectedPhotoPosition = info.position
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val info = item.menuInfo as AdapterView.AdapterContextMenuInfo
        val position = info.position

        return when (item.itemId) {
            R.id.edit_option -> {
                editPhotoName(position)
                true
            }
            R.id.retake_option -> {
                selectedPhotoPosition = position // Store the position for onActivityResult
                tomarFoto(REQUEST_RETAKE_PHOTO)
                true
            }
            R.id.delete_option -> {
                deletePhoto(position)
                true
            }
            else -> super.onContextItemSelected(item)
        }
    }

    private fun editPhotoName(position: Int) {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Editar nombre")

        val input = EditText(this)
        input.setText(photoNamesList[position])
        builder.setView(input)

        builder.setPositiveButton("Aceptar") { _, _ ->
            val newName = input.text.toString()
            val oldPath = photoPaths[position]
            val oldFile = File(oldPath)
            val newFile = File(oldFile.parent, newName)

            if (oldFile.renameTo(newFile)) {
                photoPaths[position] = newFile.absolutePath
                photoNamesList[position] = newName
                photoAdapter.notifyDataSetChanged()
                Toast.makeText(this, "Nombre actualizado", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Error al cambiar el nombre", Toast.LENGTH_SHORT).show()
            }
        }
        builder.setNegativeButton("Cancelar") { dialog, _ -> dialog.cancel() }

        builder.show()
    }

    private fun deletePhoto(position: Int) {
        val photoPath = photoPaths[position]
        val file = File(photoPath)

        if (file.delete()) {
            photoPaths.removeAt(position)
            photoNamesList.removeAt(position)
            photoAdapter.notifyDataSetChanged()

            // If the deleted photo was the one being displayed, load the first photo
            if (photoPaths.isNotEmpty()) {
                val bitmap = BitmapFactory.decodeFile(photoPaths[0])
                imgFoto.setImageBitmap(bitmap)
            } else {
                // If there are no photos left, clear the ImageView
                imgFoto.setImageResource(R.drawable.image_placeholder)
            }
            Toast.makeText(this, "Foto eliminada", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Error al eliminar la foto", Toast.LENGTH_SHORT).show()
        }
    }
}
