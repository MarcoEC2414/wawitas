package com.example.atrapalo;

import android.Manifest;
import android.content.Intent;
import android.net.Uri;
import android.provider.Settings;

import androidx.appcompat.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;

import com.daimajia.androidanimations.library.Techniques;
import com.daimajia.androidanimations.library.YoYo;
import com.google.android.material.button.MaterialButton;

import android.os.Bundle;
import android.os.Looper;
import android.telephony.SmsManager;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.atrapalo.databinding.ActivityMainBinding;
import com.example.atrapalo.databinding.DialogAddContactBinding;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MainActivity extends AppCompatActivity implements ContactAdapter.OnContactListener {

    private static final int REQUEST_CODE_PERMISSIONS = 100;
    private static final String PREF_CONTACTS = "emergency_contacts";
    private static final String PREF_SELECTED = "selected_contact";
    private static final String PREFS_NAME = "AtrapaloPrefs";

    private ActivityMainBinding binding;
    private LocationManager locationManager;
    private ContactAdapter contactAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        setSupportActionBar(binding.toolbar);
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);

        setupContactList();
        loadContacts();

        binding.btnAddContact.setOnClickListener(v -> showAddContactDialog());
        binding.btnPanic.setOnClickListener(v -> onPanicButtonPressed());

        // BOTÓN WHATSAPP CON ANIMACIÓN YOYO
        binding.btnWhatsapp.setOnClickListener(v -> {
            // Animación de rebote y escala sutil
            v.animate()
                    .scaleX(0.95f)   // reduce ancho
                    .scaleY(0.95f)   // reduce alto
                    .setDuration(100) // rápido
                    .withEndAction(() -> {
                        // Vuelve al tamaño original
                        v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(100)
                                .start();
                    })
                    .start();

            // Ejecuta la acción normal del botón
            onWhatsAppButtonPressed();
        });

        updateLocationSwitchState();
        binding.switchLocation.setOnCheckedChangeListener((buttonView, isChecked) -> {
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateLocationSwitchState();
    }

    private void updateLocationSwitchState() {
        boolean locationEnabled = isLocationEnabled();
        binding.switchLocation.setChecked(locationEnabled);
        binding.tvLocationStatus.setText(locationEnabled ? R.string.location_on : R.string.location_off);
    }

    private boolean isLocationEnabled() {
        return locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (!hasRequiredPermissions()) {
            requestRequiredPermissions();
        }
    }

    private void setupContactList() {
        contactAdapter = new ContactAdapter();
        contactAdapter.setListener(this);
        binding.rvContacts.setLayoutManager(new LinearLayoutManager(this));
        binding.rvContacts.setAdapter(contactAdapter);
    }

    private void loadContacts() {
        Set<String> set = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getStringSet(PREF_CONTACTS, new HashSet<>());
        List<String> list = new ArrayList<>(set != null ? set : new HashSet<>());
        String selected = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .getString(PREF_SELECTED, null);

        contactAdapter.setContacts(list);
        if (selected != null && list.contains(selected)) {
            contactAdapter.setSelectedPhone(selected);
        } else if (!list.isEmpty()) {
            contactAdapter.setSelectedPhone(list.get(0));
            saveSelectedContact(list.get(0));
        }

        updateEmptyState();
    }

    private void saveContacts() {
        Set<String> set = new HashSet<>(contactAdapter.getContacts());
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putStringSet(PREF_CONTACTS, set)
                .apply();
    }

    private void saveSelectedContact(String phone) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(PREF_SELECTED, phone)
                .apply();
    }

    private void updateEmptyState() {
        boolean empty = contactAdapter.getContacts().isEmpty();
        binding.tvEmptyContacts.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvContacts.setVisibility(empty ? View.GONE : View.VISIBLE);
        binding.tvSelectRecipient.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showAddContactDialog() {
        DialogAddContactBinding dialogBinding = DialogAddContactBinding.inflate(getLayoutInflater());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setView(dialogBinding.getRoot())
                .create();

        dialogBinding.btnSave.setOnClickListener(v -> {
            String input = dialogBinding.etPhone.getText() != null
                    ? dialogBinding.etPhone.getText().toString().trim()
                    : "";
            if (input.isEmpty()) {
                Snackbar.make(binding.getRoot(), R.string.error_no_contact, Snackbar.LENGTH_SHORT).show();
                return;
            }
            String phone = PeruPhoneUtils.normalize(input);
            if (phone == null) {
                Snackbar.make(binding.getRoot(), R.string.error_invalid_peru_phone, Snackbar.LENGTH_LONG).show();
                return;
            }
            contactAdapter.addContact(phone);
            if (contactAdapter.getSelectedPhone() == null) {
                contactAdapter.setSelectedPhone(phone);
                saveSelectedContact(phone);
            }
            saveContacts();
            updateEmptyState();
            dialog.dismiss();
            Toast.makeText(this, R.string.contact_saved, Toast.LENGTH_SHORT).show();
        });
        dialog.show();
    }

    @Override
    public void onContactSelected(String phone) {
        saveSelectedContact(phone);
    }

    @Override
    public void onContactDeleted(String phone) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_contact_title)
                .setMessage(getString(R.string.delete_contact_confirm, phone))
                .setPositiveButton(R.string.delete, (d, w) -> {
                    contactAdapter.removeContact(phone);
                    saveContacts();
                    updateEmptyState();
                    Toast.makeText(this, R.string.contact_deleted, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private boolean hasRequiredPermissions() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                && ContextCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestRequiredPermissions() {
        ActivityCompat.requestPermissions(this,
                new String[]{
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION,
                        Manifest.permission.SEND_SMS
                },
                REQUEST_CODE_PERMISSIONS);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE_PERMISSIONS) {
            for (int result : grantResults) {
                if (result != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, R.string.error_no_permissions, Toast.LENGTH_LONG).show();
                    return;
                }
            }
        }
    }

    private void onWhatsAppButtonPressed() {
        String targetPhone = contactAdapter.getSelectedPhone();
        if (targetPhone == null || targetPhone.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.error_no_contact, Snackbar.LENGTH_LONG).show();
            return;
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            Snackbar.make(binding.getRoot(), R.string.error_no_permissions, Snackbar.LENGTH_LONG).show();
            requestRequiredPermissions();
            return;
        }
        getLocationAndOpenWhatsApp(targetPhone);
    }

    private void onPanicButtonPressed() {
        String targetPhone = contactAdapter.getSelectedPhone();
        if (targetPhone == null || targetPhone.isEmpty()) {
            Snackbar.make(binding.getRoot(), R.string.error_no_contact, Snackbar.LENGTH_LONG).show();
            return;
        }
        if (!hasRequiredPermissions()) {
            Snackbar.make(binding.getRoot(), R.string.error_no_permissions, Snackbar.LENGTH_LONG).show();
            requestRequiredPermissions();
            return;
        }
        getLocationAndSendSms(targetPhone);
    }

    private void getLocationAndSendSms(String targetPhone) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        binding.btnPanic.setEnabled(false);
        LocationListener locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                sendLocationSms(targetPhone, location);
                locationManager.removeUpdates(this);
                runOnUiThread(() -> binding.btnPanic.setEnabled(true));
            }
        };
        Location lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (lastKnown == null) {
            lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }
        if (lastKnown != null) {
            sendLocationSms(targetPhone, lastKnown);
            binding.btnPanic.setEnabled(true);
        } else {
            boolean hasProvider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
            if (hasProvider) {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener, Looper.getMainLooper());
                }
                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, locationListener, Looper.getMainLooper());
                }
            } else {
                binding.btnPanic.setEnabled(true);
                Toast.makeText(this, R.string.error_location, Toast.LENGTH_LONG).show();
                return;
            }
            runOnUiThread(() -> {
                new android.os.Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (!binding.btnPanic.isEnabled()) {
                        locationManager.removeUpdates(locationListener);
                        binding.btnPanic.setEnabled(true);
                        Toast.makeText(MainActivity.this, R.string.error_location, Toast.LENGTH_LONG).show();
                    }
                }, 10000);
            });
        }
    }

    private void getLocationAndOpenWhatsApp(String targetPhone) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        binding.btnWhatsapp.setEnabled(false);
        LocationListener locationListener = new LocationListener() {
            @Override
            public void onLocationChanged(@NonNull Location location) {
                openWhatsAppWithLocation(targetPhone, location);
                locationManager.removeUpdates(this);
                runOnUiThread(() -> binding.btnWhatsapp.setEnabled(true));
            }
        };
        Location lastKnown = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (lastKnown == null) {
            lastKnown = locationManager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        }
        if (lastKnown != null) {
            openWhatsAppWithLocation(targetPhone, lastKnown);
            binding.btnWhatsapp.setEnabled(true);
        } else {
            boolean hasProvider = locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)
                    || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER);
            if (hasProvider) {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, locationListener, Looper.getMainLooper());
                }
                if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                    locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, locationListener, Looper.getMainLooper());
                }
            } else {
                binding.btnWhatsapp.setEnabled(true);
                Toast.makeText(this, R.string.error_location, Toast.LENGTH_LONG).show();
                return;
            }
            runOnUiThread(() -> {
                new android.os.Handler(Looper.getMainLooper()).postDelayed(() -> {
                    if (!binding.btnWhatsapp.isEnabled()) {
                        locationManager.removeUpdates(locationListener);
                        binding.btnWhatsapp.setEnabled(true);
                        Toast.makeText(MainActivity.this, R.string.error_location, Toast.LENGTH_LONG).show();
                    }
                }, 10000);
            });
        }
    }

    private void openWhatsAppWithLocation(String phone, Location location) {
        String waNumber = PeruPhoneUtils.forWhatsApp(PeruPhoneUtils.normalize(phone) != null ? PeruPhoneUtils.normalize(phone) : phone);
        if (waNumber == null) {
            runOnUiThread(() -> Toast.makeText(this, R.string.error_invalid_peru_phone, Toast.LENGTH_LONG).show());
            return;
        }
        double lat = location.getLatitude();
        double lon = location.getLongitude();
        String message = "Mi ubicación actual: https://maps.google.com/?q=" + lat + "," + lon;
        String url = "https://wa.me/" + waNumber + "?text=" + Uri.encode(message);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setData(Uri.parse(url));
        try {
            intent.setPackage("com.whatsapp");
            startActivity(intent);
        } catch (Exception e) {
            intent.setPackage(null);
            startActivity(Intent.createChooser(intent, getString(R.string.whatsapp_button)));
        }
    }

    private void sendLocationSms(String phone, Location location) {
        String normalized = PeruPhoneUtils.normalize(phone);
        if (normalized != null) phone = normalized;
        double lat = location.getLatitude();
        double lon = location.getLongitude();
        String message = "ATTRAPALO YA - ALERTA DE PÁNICO\n\nNecesito ayuda urgente.\nMi ubicación: https://maps.google.com/?q=" + lat + "," + lon;
        try {
            SmsManager smsManager = SmsManager.getDefault();
            if (message.length() > 160) {
                java.util.ArrayList<String> parts = smsManager.divideMessage(message);
                smsManager.sendMultipartTextMessage(phone, null, parts, null, null);
            } else {
                smsManager.sendTextMessage(phone, null, message, null, null);
            }
            runOnUiThread(() -> Toast.makeText(this, R.string.sms_sent, Toast.LENGTH_LONG).show());
        } catch (Exception e) {
            runOnUiThread(() -> Toast.makeText(this, R.string.sms_error, Toast.LENGTH_LONG).show());
        }
    }
}